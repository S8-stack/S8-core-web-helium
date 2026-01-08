package com.s8.core.web.helium.http2.v1.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_FrameType;
import com.s8.core.web.helium.http2.v1.HTTP2_Error;
import com.s8.core.web.helium.http2.v1.bytes.BytesBlock;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_Frame;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_FrameHeader;

public class ReceiveFrameHeader extends ReactiveFunction {

	private BytesBlock inputBuffer;

	private HTTP2_FrameType assertedType;
	
	public ReceiveFrameHeader(Http2Inbound inbound) {
		super(inbound);
		inputBuffer = new BytesBlock(HTTP2_FrameHeader.FRAME_HEADER_LENGTH);
	}
	
	public void assertFrameType(HTTP2_FrameType assertedType) {
		this.assertedType = assertedType;
	}

	
	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {

		inputBuffer.pullFromBuffer(buffer);

		if(inputBuffer.isFilled()) {

			HTTP2_FrameHeader header = new HTTP2_FrameHeader();
			header.parse(inputBuffer);

			if(header.length>inbound.getEndpointSettings().maxFrameSize) {

				/*
				 * An endpoint MUST send an error code of FRAME_SIZE_ERROR if a frame
				 * exceeds the size defined in SETTINGS_MAX_FRAME_SIZE, exceeds any
				 * limit defined for the frame type, or is too small to contain
				 * mandatory frame data. A frame size error in a frame that could alter
				 * the state of the entire connection MUST be treated as a connection
				 * error (Section 5.4.1);
				 */
				// send connection error
				return new HandleError(inbound, HTTP2_Error.FRAME_SIZE_ERROR);
			}

			HTTP2_Frame frame = header.createFrame();
			
			// cannot match frame type, so stop here
			if(frame==null) { 
				return new HandleError(inbound, HTTP2_Error.PROTOCOL_ERROR);
			}

			// type checking if asserted
			if(assertedType!=null && frame.getType()!=assertedType) {
				return new HandleError(inbound, HTTP2_Error.PROTOCOL_ERROR);
			}
			
			/* set data */
			HTTP2_Error error = frame.setHeader(header);
			if(error!= HTTP2_Error.NO_ERROR) {
				return new HandleError(inbound, error);
			}

			// now, start to receive body
			// HTTP2_Error.NO_ERROR; // go for next reception
			return new ReceiveFramePayload(inbound, frame, header.length);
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
			 // OK but not enough bytes, continue acquiring	
			// return HTTP2_Error.NO_ERROR;
			return this;
		}
	}

}
