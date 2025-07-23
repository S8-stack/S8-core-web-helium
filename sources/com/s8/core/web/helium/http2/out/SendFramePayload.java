package com.s8.core.web.helium.http2.out;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_Frame;
import com.s8.core.web.helium.http2.utilities.BytesBlock;

class SendFramePayload extends ReactiveFunction {
	
	private HTTP2_Frame frame;
	
	private BytesBlock payload;
	
	public SendFramePayload(Http2Outbound outbound, HTTP2_Frame frame) {
		super(outbound, false); /* by construction, send a frame payload never exhaust queue */
		this.frame = frame;
	}

	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		if(payload==null) {
			payload = frame.composePayload();
		}
		
		if(payload.pushToBuffer(buffer)) {
			return new SendFrameHeader(outbound, false);	
		}
		else {
			return this; /* HTTP2_Error.NO_ERROR; */
		}
		// else { } -> keep on pushing...
		
		//outbound.setAlive(false); // TODO : to be removed in prod (for debugging only)
		
	}

}
