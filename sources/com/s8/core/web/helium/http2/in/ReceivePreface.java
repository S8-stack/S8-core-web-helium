package com.s8.core.web.helium.http2.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_Error;
import com.s8.core.web.helium.http2.HTTP2_Preface;
import com.s8.core.web.helium.http2.frames.HTTP2_FrameType;

/**
 * 
 * The client connection preface starts with a sequence of 24 octets, which in
 * hex notation is:
 * 
 * 0x505249202a20485454502f322e300d0a0d0a534d0d0a0d0a
 * 
 * That is, the connection preface starts with the string "PRI *
 * HTTP/2.0\r\n\r\nSM\r\n\r\n"."
 * 
 * @author pc
 *
 */
class ReceivePreface extends ReactiveFunction {

	private int index;

	public ReceivePreface(Http2Inbound inbound) {
		super(inbound);
		index = 0;
	}


	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		while(buffer.hasRemaining()) {
			byte b = buffer.get();
			if(b!=HTTP2_Preface.BYTES[index]) {
				// exit connection
				inbound.close();
				
				/*
				 * Clients and servers MUST treat an invalid connection preface as a connection
				 * error (Section 5.4.1) of type PROTOCOL_ERROR. A GOAWAY frame (Section 6.8)
				 * MAY be omitted in this case, since an invalid preface indicates that the peer
				 * is not using HTTP/2.
				 */
				return new HandleError(inbound, HTTP2_Error.PROTOCOL_ERROR);
			}
			index++;
			if(index==HTTP2_Preface.LENGTH) {
				
				if(inbound.isVerbose()) {
					System.out.println("[HTTP2] Preface received!!");
				}
				
				// reach end
				ReceiveFrameHeader state = new ReceiveFrameHeader(inbound);
				
				/*
				 * [RFC 7540] This sequence MUST be followed by a SETTINGS frame (Section 6.5),
				 * which MAY be empty
				 */
				state.assertFrameType(HTTP2_FrameType.SETTINGS);
				
				//HTTP2_Error.NO_ERROR;
				return state;
			}
		}
		
		
		// return HTTP2_Error.NO_ERROR;
		return this;
	}

}
