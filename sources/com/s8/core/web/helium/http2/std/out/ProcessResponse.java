package com.s8.core.web.helium.http2.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Iterator;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.settings.Http2ArchSettings;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.InternalMessage;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_CONTINUATION;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_DATA;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_HEADERS;
import com.s8.core.web.helium.http2.std.out.hpack.HPACK_Encoder;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;
import com.s8.core.web.helium.http2.std.out.response.Http2ResponseHeader;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

public class ProcessResponse extends OutboundOperation {
	

	public final static int OUTFLOW_DATA_BUFFER_SIZE = 16384;
	
	private final Http2Response response;
	
	private final int streamIdentifier;

	public ProcessResponse(Http2Outbound outbound, Http2Response response) {
		super(outbound);
		this.response = response;
		this.streamIdentifier = response.stream.getIdentifier();
	}

	@Override
	public int process(ByteBuffer buffer) {
		
		/*
		 * The client has reset this stream in the meantime. To be checked before encoding
		 * the headers, since encoding changes the state of the compression.
		 */
		if(outbound.connection.getStream(streamIdentifier) != response.stream) { return InternalMessage.MOVE_NEXT; }
		
		/* <headers> */


		LinkedBytes fragment = response.getDataFragmentHead();
		boolean hasBody = fragment != null;
		
		boolean isVerbose = outbound.isVerbose();

		/**
		 * Ensure headers frame are sent contiguously
		 */

		boolean isContinuation = false;
		Iterator<Http2ResponseHeader> i = response.getHeadersIterator();
		HPACK_Encoder encoder = outbound.encoder;
		
		/** push all headers to HPACK data */
		while(i.hasNext()) {
			HPACK_Data data = new HPACK_Data(new byte[OUTFLOW_DATA_BUFFER_SIZE]);
		
			/* bundle as much as possible */
			boolean isBundling = true;
			while(isBundling && i.hasNext()) {
				Http2ResponseHeader header = i.next();
				if(header!=null) {
					if(isVerbose) {
						System.out.println("[HTTP2_Stream] pushing header to data: "+header);
						LOG.record(DEBUG, ProcessResponse.class, null, "HTTP2_Stream", "pushing header to data: "+header);
					}
					
					try {
						encoder.encode(data, header);
					} catch (IOException e) {
						e.printStackTrace();
						LOG.record(EXCEPTION, ProcessResponse.class, null, "HTTP2_Stream", "Failed to encode header", LOG.format(e));
						return InternalMessage.THROW_ERROR | (HTTP2_Error.COMPRESSION_ERROR << 8);
					}
					isBundling = data.getIndex()<OUTFLOW_DATA_BUFFER_SIZE/2;	
				}
			}
			
			if(!isContinuation) { // first headers frame
				int padding = 4;
				boolean isEndOfHeaders = !i.hasNext();
				sendFrame_HEADERS(data, padding, isEndOfHeaders, !hasBody);
				isContinuation = true;
			}
			else { // next headers frame
				sendFrame_CONTINUATION(data, !i.hasNext());
			}
		}

		/* </headers> */

		/* <payload> */
		
		
		
		
		Http2ArchSettings settings = outbound.settings;
		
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
		if(hasBody) { fragment = fragment.recut(settings.getMaxFrameSize() - 256); }
		
		while(fragment!=null) {
			
			boolean isEndOfStream = !(fragment.next!=null);
			sendFrame_DATA(fragment, isEndOfStream);
			
			fragment = fragment.next;
		}
		/* </payload> */
		
		
		outbound.connection.resumeSending();
		
		return InternalMessage.MOVE_NEXT;
	}

	
	
	public void sendFrame_HEADERS(HPACK_Data data, int padding, boolean isEndOfHeaders, boolean isEndOfStream) {
		SendFrame_HEADERS task = new SendFrame_HEADERS(outbound, streamIdentifier, data);
		task.setPadding(4);
		task.isEndOfHeaders = isEndOfHeaders;
		task.isEndOfStream = isEndOfStream;
		outbound.pushOp(task);
	}
	
	
	public void sendFrame_CONTINUATION(HPACK_Data data, boolean isEndOfHeaders) {
		SendFrame_CONTINUATION task = new SendFrame_CONTINUATION(outbound, streamIdentifier, data, isEndOfHeaders);
		outbound.pushOp(task);
	}
	

	public void sendFrame_DATA(LinkedBytes fragment, boolean isEndOfStream) {
		outbound.pushOp(new SendFrame_DATA(outbound, streamIdentifier, fragment, isEndOfStream));
	}
	
	

}
