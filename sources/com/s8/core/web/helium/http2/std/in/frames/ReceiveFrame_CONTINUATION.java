package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.OK;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;


/**
 * <h1>CONTINUATION</h1>
 * <p>
 * The CONTINUATION frame (type=0x9) is used to continue a sequence of
 *  header block fragments (Section 4.3). Any number of CONTINUATION frames 
 *  can be sent, as long as the preceding frame is on the same stream 
 *  and is a HEADERS, PUSH_PROMISE, or CONTINUATION frame without
 *  the END_HEADERS flag set.
 * </p>
 * <pre>
 *  +---------------------------------------------------------------+
 *  | Header Block Fragment (*) ...
 *  +---------------------------------------------------------------+
 *  Figure 15: CONTINUATION Frame Payload
 * </pre>
 * 
 * @author pc
 *
 */
public class ReceiveFrame_CONTINUATION extends ReceiveFramePayload {


	/**
	 * <h1>END_HEADERS</h1>
	 * When set, bit 2 indicates that this frame ends a  header block (Section 4.3). 
	 * If the END_HEADERS bit is not set, this frame MUST be followed by another 
	 * CONTINUATION frame. A receiver MUST treat the receipt of any other type of 
	 * frame or a frame on a different stream as a connection error (Section 5.4.1) 
	 * of type PROTOCOL_ERROR.
	 */
	public boolean isEndOfHeaders;

	//public int streamIdentifier;

	//public int payloadLength; 

	
	private boolean isHeaderConsumed = false;
	

	private boolean isPayloadReceived = false;
	
	
	public ReceiveFrame_CONTINUATION(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
	}
	
	
	public int read(ByteBuffer buffer) throws IOException {
		
		/* frame header */
		if(!isHeaderConsumed) {
			

			/* <flags> */

			//END_HEADERS (0x4): 
			isEndOfHeaders = ((flags & 0x4) == 0x4);

			/* </flags> */
			
			isHeaderConsumed = true;
		}
		
		if(!isPayloadReceived) {
			
			/* receive payload */
			if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_NETWORK_BYTES; }
			byte[] bytes = new byte[payloadLength];
			buffer.get(bytes);
			isPayloadReceived = true;
			
			int result = OK;
			if(payloadLength == 0) { result = inbound.connection.onControlFrameReceived(); }
			
			/* consume payload */
			if(result == OK) {
				result = inbound.appendToHeaderBlock(streamIdentifier, bytes, 0, payloadLength, isEndOfHeaders);
			}
			if((result & 0xff) == THROW_ERROR) { return result; }
		}
		
		return MOVE_NEXT;
	}

	
	

	
}
