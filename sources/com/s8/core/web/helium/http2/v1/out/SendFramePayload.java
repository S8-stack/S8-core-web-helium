package com.s8.core.web.helium.http2.v1.out;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v1.bytes.OutputH2Bytes;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_Frame;

class SendFramePayload extends ReactiveFunction {
	
	public final static int MAX_NB_RETRIES = 256;
	
	private HTTP2_Frame frame;
	
	private OutputH2Bytes payload = null;
	
	private int nRetries = 0;
	
	public SendFramePayload(Http2Outbound outbound, HTTP2_Frame frame) {
		super(outbound); /* by construction, send a frame payload never exhaust queue */
		this.frame = frame;
	}

	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		
		if(payload == null) {
			payload = new OutputH2Bytes(frame.composePayload());
		}
		
		/* main action : push payload to buffer */
		payload.pushToBuffer(buffer);
		
		if(payload.hasAllBeenPushed()) {
			/* roll to a new cycle */
			return new SendFrameHeader(outbound);	
		}
		else if(!payload.hasStalled()) {
			/* retry */
			nRetries = 0; /* reset counter */
			return this;
		}
		else if(nRetries++ < MAX_NB_RETRIES){
			// else { } -> keep on pushing...
			return this;
		}
		else {
			/* we failed to push bytes to buffer for too long. We stop here */
			return null;
		}
		
		//outbound.setAlive(false); // TODO : to be removed in prod (for debugging only)
		
	}

}
