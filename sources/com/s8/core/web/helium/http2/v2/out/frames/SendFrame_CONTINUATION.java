package com.s8.core.web.helium.http2.v2.out.frames;

import java.nio.ByteBuffer;

import static com.s8.core.web.helium.http2.v2.InternalMessage.*;

import com.s8.core.web.helium.http2.v2.arch.frames.HTTP2_CONTINUATION_Frame;
import com.s8.core.web.helium.http2.v2.arch.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;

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
public class SendFrame_CONTINUATION extends SendFrame {

	
	
	public final HPACK_Data headersFragment;


	/**
	 * <h1>END_HEADERS</h1>
	 * When set, bit 2 indicates that this frame ends a  header block (Section 4.3). 
	 * If the END_HEADERS bit is not set, this frame MUST be followed by another 
	 * CONTINUATION frame. A receiver MUST treat the receipt of any other type of 
	 * frame or a frame on a different stream as a connection error (Section 5.4.1) 
	 * of type PROTOCOL_ERROR.
	 */
	public final boolean isEndOfHeaders;




	private boolean isPayloadSent = false;



	public SendFrame_CONTINUATION(Http2Outbound outbound, int streamIdentifier, HPACK_Data headersFragment, boolean isEndOfHeaders) {
		super(outbound, streamIdentifier);
		this.headersFragment = headersFragment;
		this.isEndOfHeaders = isEndOfHeaders;
	}

	@Override
	public int getType() {
		return HTTP2_CONTINUATION_Frame.CODE;
	}


	@Override
	public void initializeHeader() {
		// recompute payload length before shipping
		int size = headersFragment.getIndex();

		payloadLength = size;

		/* <flags> */
		flags = 0x00;

		//END_HEADERS (0x4): 
		if(isEndOfHeaders) {
			flags |= 0x4;
		}
		/* </flags> */

	}


	@Override
	public int sendPayload(ByteBuffer buffer) {
		if(!isPayloadSent) {

			if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_BUFFER_SPACE; }

			buffer.put(headersFragment.getBytes(), 0, headersFragment.getIndex());

			isPayloadSent = true;
		}
		return MOVE_NEXT;
	}




}
