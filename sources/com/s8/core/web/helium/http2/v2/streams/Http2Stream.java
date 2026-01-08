package com.s8.core.web.helium.http2.v2.streams;

import static com.s8.core.web.helium.http2.v2.InternalMessage.OK;
import static com.s8.core.web.helium.http2.v2.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.util.Iterator;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.v2.HTTP2_Error;
import com.s8.core.web.helium.http2.v2.Http2Connection;
import com.s8.core.web.helium.http2.v2.Http2SettingsV2;
import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.arch.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.in.request.Http2Request;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_CONTINUATION;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_DATA;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_HEADERS;
import com.s8.core.web.helium.http2.v2.out.response.Http2Response;
import com.s8.core.web.helium.http2.v2.out.response.Http2ResponseHeader;

public class Http2Stream {
	
	public final static int CONNECTION_LEVEL_ID = 0x00;
	
	private int identifier;

	private HTTP2_StreamState state;

	public final Http2Connection endpoint;

	public final Http2Outbound outbound;
	
	public Http2Stream previous;

	public Http2Stream next;

	/**
	 * message in the process of being received
	 */
	private Http2Request receivedMessage;


	private int awaitedDataLength;

	private boolean isVerbose;

	/**
	 * Status flag:
	 * <ul>
	 * <li><b>true</b>: wait for headers</li>
	 * <li><b>false</b>: wait for data</li>
	 * </ul>
	 * 
	 */
	private boolean isWaitingForHeaders;

	public Http2Stream(Http2Connection endpoint, int identifier, boolean isVerbose) {
		super();
		this.endpoint = endpoint;
		this.outbound = endpoint.outbound;
		
		this.identifier = identifier;
		this.isVerbose = isVerbose;

		/* 
		 * [RFC-7540] All streams start in the "idle" state.
		 */
		state = HTTP2_StreamState.IDLE;
		isWaitingForHeaders = true;
	}

	public int getIdentifier() {
		return identifier;
	}

	public void setState(HTTP2_StreamState state) {
		this.state = state;
	}

	public HTTP2_StreamState getState() {
		return state;
	}

	
	
	public int pushHeaders(HPACK_Data data, boolean isEndOfHeaders) {

		if(!isWaitingForHeaders) {
			return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
		}

		if(receivedMessage==null) {
			receivedMessage = new Http2Request(endpoint.HPACK_getContext(), this);
		}

		// decode and push headers
		endpoint.getDecoder().decode(data, header -> {

			/*
			if(isVerbose) {
				System.out.println("[HTTP2_HEADERS_Frame] > "+header);	
			}
			*/

			if(header.matchName(Http2HeaderField.CONTENT_LENGTH.nameBytes)) {
				awaitedDataLength = Integer.parseInt(header.value);
			}

			receivedMessage.setHeader(header);	
		});

		if(isEndOfHeaders) {
			// do not wait for data to release message
			if(!receivedMessage.isWaitingForData()) {
				notifyMessage();
			}
			else {
				isWaitingForHeaders = false;
			}
		}
		return OK;
	}

	
	public int pushData(LinkedBytes fragment) {
		if(receivedMessage==null || isWaitingForHeaders) {
			return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
		}
		receivedMessage.appendDataFragment(fragment);
		awaitedDataLength-=fragment.length;

		// fire message
		if(awaitedDataLength==0) {
			notifyMessage();
		}
		return OK;
	}


	private void notifyMessage() {
		endpoint.onMessageReceived(receivedMessage);
		receivedMessage = null;
		isWaitingForHeaders = true;
	}





	public boolean isClosed() {
		return state == HTTP2_StreamState.CLOSED;
	}

	public void close() {

	}

	public void remoteClose() {
		state = HTTP2_StreamState.REMOTE_HALF_CLOSED;
	}


	public final static int OUTFLOW_DATA_BUFFER_SIZE = 16384;


	public void sendMessage(Http2Response response) throws IOException {


		/* <headers> */


		boolean isSending = true;

		/**
		 * Ensure headers frame are sent contiguously
		 */

		boolean isContinuation = false;
		Iterator<Http2ResponseHeader> i = response.getHeadersIterator();
		
		/** push all headers to HPACK data */
		while(i.hasNext()) {
			HPACK_Data data = new HPACK_Data(new byte[OUTFLOW_DATA_BUFFER_SIZE]);
		
			/* bundle as much as possible */
			boolean isBundling = true;
			while(isBundling && (isSending = i.hasNext())) {
				Http2ResponseHeader header = i.next();
				if(header!=null) {
					if(isVerbose) {
						System.out.println("[HTTP2_Stream] pushing header to data: "+header);
					}
					endpoint.getEncoder().encode(data, header);
					isBundling = data.getIndex()<OUTFLOW_DATA_BUFFER_SIZE/2;	
				}
			}
			
			if(!isContinuation) { // first headers frame
				int padding = 4;
				boolean isEndOfHeaders = !isSending;
				sendFrame_HEADERS(data, padding, isEndOfHeaders);
				isContinuation = true;
			}
			else { // next headers frame
				sendFrame_CONTINUATION(data, !isSending);
			}
		}

		/* </headers> */

		/* <payload> */
		
		
		
		
		Http2SettingsV2 settings = endpoint.getSettings();
		LinkedBytes fragment = response.getDataFragmentHead();
		
		/*
		long totalPayloadSize = fragment.getBytecount();
		if(totalPayloadSize > settings.initialWindowSize) {
			HTTP2_WINDOW_UPDATE_Frame frame = new HTTP2_WINDOW_UPDATE_Frame();
			frame.streamIdentifier = identifier;
			frame.windowSizeIncrement = (int) (2 * totalPayloadSize + settings.initialWindowSize);
			endpoint.send(frame);
		}
		*/
		
		// recut to match max frame size (with safety margin)
		fragment = fragment.recut(settings.maxFrameSize - 256);
		
		while(fragment!=null) {
			
			boolean isEndOfStream = !(fragment.next!=null);
			sendFrame_DATA(fragment, isEndOfStream);
			
			fragment = fragment.next;
		}
		/* </payload> */
	}


	public void setPriority(boolean isExclusive, int streamDependency, int weight) {
		// TODO implement priority queue in HTTP2_Outbound and use priority information
	}
	
	
	
	public void sendFrame_HEADERS(HPACK_Data data, int padding, boolean isEndOfHeaders) {
		SendFrame_HEADERS task = new SendFrame_HEADERS(outbound, identifier, data);
		task.setPadding(4);
		task.isEndOfHeaders = isEndOfHeaders;
		outbound.push(task);
	}
	
	
	public void sendFrame_CONTINUATION(HPACK_Data data, boolean isEndOfHeaders) {
		SendFrame_CONTINUATION task = new SendFrame_CONTINUATION(outbound, identifier, data, isEndOfHeaders);
		outbound.push(task);
	}
	

	public void sendFrame_DATA(LinkedBytes fragment, boolean isEndOfStream) {
		outbound.push(new SendFrame_DATA(outbound, identifier, fragment, isEndOfStream));
	}
	
}
