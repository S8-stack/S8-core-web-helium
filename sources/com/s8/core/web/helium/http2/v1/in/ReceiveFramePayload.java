package com.s8.core.web.helium.http2.v1.in;

import java.nio.ByteBuffer;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

import com.s8.core.web.helium.http2.v1.HTTP2_Error;
import com.s8.core.web.helium.http2.v1.bytes.BytesBlock;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_Frame;

class ReceiveFramePayload extends ReactiveFunction {

	private HTTP2_Frame frame;

	private BytesBlock inputBuffer;

	public ReceiveFramePayload(Http2Inbound inbound, HTTP2_Frame frame, int payloadLength) {
		super(inbound);
		this.frame = frame;
		this.inputBuffer = new BytesBlock(payloadLength);
	}

	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		inputBuffer.pullFromBuffer(buffer);
		if(inputBuffer.isFilled()) {


			if(inbound.isVerbose()) {
				DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
				Date date = new Date();
				System.out.println("[HTTP2] Frame received: "+frame.getType()+" at "+dateFormat.format(date));
			}

			// get payload
			HTTP2_Error error = frame.parsePayload(inputBuffer);
			if(error != HTTP2_Error.NO_ERROR) { return new HandleError(inbound, error); }

			//inbound.onFrameReceived(frame);
			error = frame.onReceived(inbound.getEndpoint());
			if(error != HTTP2_Error.NO_ERROR) { return new HandleError(inbound, error); }
			
			// start listening for new frame (NO_ERROR)
			return new ReceiveFrameHeader(inbound);
		}
		else {
			/*
			 * We need to have a completely transferred block to start parsing
			 * (note: recopy has been preferred to full asynchronous code (with -for instance- states for each of the parsing steps), 
			 * for the following reasons:
			 * <ul>
			 * <li> sake of code readability and simplicity</li>
			 * <li> by block recopy overhead is small</li>
			 * </ul>
			 */
			//return HTTP2_Error.NO_ERROR; // Shadock keeps pumping
			return this;
		}
	}
}
