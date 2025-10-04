package com.s8.core.web.helium.http2.out;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_Frame;

class SendFramePayload extends ReactiveFunction {
	
	private HTTP2_Frame frame;
	
	private boolean isPayloadComposed = false;
	
	private byte[] payloadBytes;
	
	private int position;
	
	private int length;
	
	public SendFramePayload(Http2Outbound outbound, HTTP2_Frame frame) {
		super(outbound); /* by construction, send a frame payload never exhaust queue */
		this.frame = frame;
	}

	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		
		if(!isPayloadComposed) {
			payloadBytes = frame.composePayload();
			position = 0;
			length = payloadBytes.length;
			isPayloadComposed = true;
		}
		
		int p = position;
		int n = Math.min(buffer.remaining(), length - position);
		buffer.put(payloadBytes, position, n);
		position += n;
		
		boolean hasAllBytesBeenPushed = position == length;
		boolean hasStalled = p == position;
		
		if(hasAllBytesBeenPushed) {
			return new SendFrameHeader(outbound);	
		}
		if(!hasStalled) {
			return this; /* HTTP2_Error.NO_ERROR; */
		}
		else {
			return null;
		}
		// else { } -> keep on pushing...
		
		//outbound.setAlive(false); // TODO : to be removed in prod (for debugging only)
		
	}

}
