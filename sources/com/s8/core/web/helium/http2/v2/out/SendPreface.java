package com.s8.core.web.helium.http2.v2.out;

import java.nio.ByteBuffer;


import static com.s8.core.web.helium.http2.v2.InternalMessage.*;

import com.s8.core.web.helium.http2.HTTP2_Protocol;

/**
 * 
 * The client connection preface starts with a sequence of 24 octets, which in
 * hex notation is:
 * <pre>
 * 0x505249202a20485454502f322e300d0a0d0a534d0d0a0d0a
 * </pre>
 * That is, the connection preface starts with the string "PRI *
 * HTTP/2.0\r\n\r\nSM\r\n\r\n"."
 * 
 * @author pc
 *
 */
class SendPreface extends Http2OutboundOperation {
	
	private int index = 0;
	
	private boolean isPrefaceSent = false;

	public SendPreface(Http2Outbound outbound) {
		super(outbound);
	}

	@Override
	public int process(ByteBuffer buffer) {
		if(!isPrefaceSent) {
			while(buffer.hasRemaining() && index < HTTP2_Protocol.PREFACE_LENGTH) {
				buffer.put(HTTP2_Protocol.PREFACE_BYTES[index]);
				index++;
				
			}	
			if(index == HTTP2_Protocol.PREFACE_LENGTH) {
				isPrefaceSent = true;
			}
		}
		
		return isPrefaceSent ? MOVE_NEXT : STOP_AND_GET_MORE_BUFFER_SPACE;
	}

}
