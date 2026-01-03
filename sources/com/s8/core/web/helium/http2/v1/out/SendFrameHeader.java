package com.s8.core.web.helium.http2.v1.out;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v1.bytes.OutputH2Bytes;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_Frame;


/**
 * 
 */
class SendFrameHeader extends ReactiveFunction {

	private HTTP2_Frame frame;
	
	private OutputH2Bytes bytes;
	
	

	public SendFrameHeader(Http2Outbound outbound) {
		super(outbound);
	}
	
	

	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		if(frame==null) { // no frame loaded
			
			/* retrieve next frame */
			frame = outbound.queue.poll();
			
			
			if(frame!=null) {
				
				/* compose header bytes */
				bytes = new OutputH2Bytes(frame.getHeader().compose());
				
				
				if(outbound.isVerbose()) {
					System.out.println("[SendingFrameHeader] Start sending frame: "+frame.getType());
				}
				
				bytes.pushToBuffer(buffer);
				
				if(bytes.hasAllBeenPushed()) {
					// if successfully pushed all bytes to buffer, move to next state...
					return new SendFramePayload(outbound, frame);
				}
				else {
					// else: keep on pushing header
					return this;
				}
			}
			else {
				// queue has been exhausted, so reset to default mode for next restart
				return null;
			}
		}
		else { // keep on pushing header
			bytes.pushToBuffer(buffer);
			
			if(bytes.hasAllBeenPushed()) {
				// if successfully pushed all bytes to buffer, move to next state...
				return new SendFramePayload(outbound, frame);
			}
			else { // keep on pushing header
				return this;
			}
		}
		
		/*
		 * We need to have a completely transferred block to start parsing
		 * (note: recopy has been preferred to full asynchronous code (with -for instance- states for each of the parsing steps), 
		 * for the following reasons:
		 * <ul>
		 * <li> sake of code readability and simplicity</li>
		 * <li> by block recopy overhead is small</li>
		 * </ul>
		 */
		
		
	}

}
