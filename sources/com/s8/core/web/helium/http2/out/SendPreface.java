package com.s8.core.web.helium.http2.out;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_Preface;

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
class SendPreface extends ReactiveFunction {
	
	private int index;

	public SendPreface(Http2Outbound outbound) {
		super(outbound, false);
		index = 0;
	}

	
	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		while(buffer.hasRemaining()) {
			buffer.put(HTTP2_Preface.BYTES[index]);
			index++;
			if(index == HTTP2_Preface.LENGTH) {
				return new SendFrameHeader(outbound, false);
			}
		}
		return this; //HTTP2_Error.NO_ERROR;
	}

}
