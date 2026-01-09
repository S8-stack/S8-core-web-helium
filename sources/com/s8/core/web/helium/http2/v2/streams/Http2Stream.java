package com.s8.core.web.helium.http2.v2.streams;

import static com.s8.core.web.helium.http2.v2.InternalMessage.OK;
import static com.s8.core.web.helium.http2.v2.InternalMessage.THROW_ERROR;

import java.io.IOException;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.v2.HTTP2_Error;
import com.s8.core.web.helium.http2.v2.Http2ConnectionV2;
import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.arch.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.in.request.Http2Request;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;
import com.s8.core.web.helium.http2.v2.out.ProcessResponse;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_CONTINUATION;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_DATA;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_HEADERS;
import com.s8.core.web.helium.http2.v2.out.response.Http2Response;

public class Http2Stream {
	
	public final static int CONNECTION_LEVEL_ID = 0x00;
	
	private int identifier;

	private HTTP2_StreamState state;

	public final Http2ConnectionV2 endpoint;

	public final Http2Outbound outbound;
	
	public Http2Stream previous;

	public Http2Stream next;

	/**
	 * message in the process of being received
	 */
	private Http2Request receivedMessage;


	private int awaitedDataLength;


	/**
	 * Status flag:
	 * <ul>
	 * <li><b>true</b>: wait for headers</li>
	 * <li><b>false</b>: wait for data</li>
	 * </ul>
	 * 
	 */
	private boolean isWaitingForHeaders;

	public Http2Stream(Http2ConnectionV2 endpoint, int identifier) {
		super();
		this.endpoint = endpoint;
		this.outbound = endpoint.outbound;
		
		this.identifier = identifier;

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

	
	
	public int pushHeaders(HPACK_Data data, boolean isEndOfHeaders) throws IOException {

		if(!isWaitingForHeaders) {
			return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
		}

		if(receivedMessage==null) {
			receivedMessage = new Http2Request(this);
		}

		// decode and push headers
		endpoint.inbound.decoder.decode(data, header -> {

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
			if(!Heuristics.isWaitingForData(receivedMessage)) {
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
		outbound.pushOp(new ProcessResponse(outbound, response));
	}


	public void setPriority(boolean isExclusive, int streamDependency, int weight) {
		// TODO implement priority queue in HTTP2_Outbound and use priority information
	}
	
	
	
	public void sendFrame_HEADERS(HPACK_Data data, int padding, boolean isEndOfHeaders) {
		SendFrame_HEADERS task = new SendFrame_HEADERS(outbound, identifier, data);
		task.setPadding(4);
		task.isEndOfHeaders = isEndOfHeaders;
		outbound.pushOp(task);
	}
	
	
	public void sendFrame_CONTINUATION(HPACK_Data data, boolean isEndOfHeaders) {
		SendFrame_CONTINUATION task = new SendFrame_CONTINUATION(outbound, identifier, data, isEndOfHeaders);
		outbound.pushOp(task);
	}
	

	public void sendFrame_DATA(LinkedBytes fragment, boolean isEndOfStream) {
		outbound.pushOp(new SendFrame_DATA(outbound, identifier, fragment, isEndOfStream));
	}
	
}
