package com.s8.core.web.helium.http2.v2.in.frames;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v2.HTTP2_Error;
import com.s8.core.web.helium.http2.v2.frames.HTTP2_CONTINUATION_Frame;
import com.s8.core.web.helium.http2.v2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.in.Http2Inbound;
import com.s8.core.web.helium.http2.v2.streams.HTTP2_Stream;
import com.s8.core.web.helium.http2.v2.streams.HTTP2_StreamState;

import static com.s8.core.web.helium.http2.v2.InternalMessage.*;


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


	public final HTTP2_CONTINUATION_Frame frame;

	
	private boolean isHeaderConsumed = false;
	

	private boolean isPayloadReceived = false;
	
	
	public ReceiveFrame_CONTINUATION(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
		frame = new HTTP2_CONTINUATION_Frame();
		frame.header = header;
	}
	
	
	public int read(ByteBuffer buffer) {
		
		/* frame header */
		if(!isHeaderConsumed) {
			

			/* <flags> */

			//END_HEADERS (0x4): 
			frame.isEndOfHeaders = ((flags & 0x4) == 0x4);

			/* </flags> */
			
			isHeaderConsumed = true;
		}
		
		if(!isPayloadReceived) {
			
			/* receive payload */
			if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_NETWORK_BYTES; }
			byte[] bytes = new byte[payloadLength];
			frame.headersFragment = new HPACK_Data(bytes, 0, payloadLength);			
			
			
			/* consume payload */
			HTTP2_Stream stream = inbound.connection.getStream(streamIdentifier);

			// check state
			if(stream.getState() != HTTP2_StreamState.OPEN) {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR >> 8);
			}

			stream.pushHeaders(frame.headersFragment, frame.isEndOfHeaders);

			if(frame.isEndOfHeaders) {
				stream.remoteClose();
			}
			
			return MOVE_NEXT;
		}
		
		return MOVE_NEXT;
	}


	
}
