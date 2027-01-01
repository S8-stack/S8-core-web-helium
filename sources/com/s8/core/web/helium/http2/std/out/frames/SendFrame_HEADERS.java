package com.s8.core.web.helium.http2.std.out.frames;


import static com.s8.core.web.helium.http2.std.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_HEADERS_Frame;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;


/**
 * <h1>[RFC-7540/6.2] HEADERS</h1>
 * <p>
 * The HEADERS frame (type=0x1) is used to open a stream (Section 5.1), and
 * additionally carries a header block fragment. HEADERS frames can be sent on a
 * stream in the "idle", "reserved (local)", "open", or "half-closed (remote)"
 * state.
 * </p>
 * <pre>
 * +---------------+
 * |Pad Length? (8)|
 * +-+-------------+-----------------------------------------------+
 * |E|                 Stream Dependency? (31)                     |
 * +-+-------------+-----------------------------------------------+
 * |  Weight? (8)  |
 * +-+-------------+-----------------------------------------------+
 * |                   Header Block Fragment (*)                 ...
 * +---------------------------------------------------------------+
 * |                           Padding (*)                       ...
 * +---------------------------------------------------------------+
 * 		Figure 7: HEADERS Frame Payload
 * </pre>
 * <p>
 * 
 * The HEADERS frame changes the connection state as described in Section 4.3.
 * 
 * The HEADERS frame can include padding. Padding fields and flags are identical
 * to those defined for DATA frames (Section 6.1). Padding that exceeds the size
 * remaining for the header block fragment MUST be treated as a PROTOCOL_ERROR.
 * 
 * Prioritization information in a HEADERS frame is logically equivalent to a
 * separate PRIORITY frame, but inclusion in HEADERS avoids the potential for
 * churn in stream prioritization when new streams are created. Prioritization
 * fields in HEADERS frames subsequent to the first on a stream reprioritize the
 * stream (Section 5.3.3).
 * 
 * @author pc
 *
 */
public class SendFrame_HEADERS extends SendFrame {


	@Override
	public int getType() {
		return HTTP2_HEADERS_Frame.CODE;
	}



	/**
	 * <h1>END_STREAM</h1>
	 * <p>
	 * When set, bit 0 indicates that the header block (Section 4.3) is the last
	 * that the endpoint will send for the identified stream.
	 * A HEADERS frame carries the END_STREAM flag that signals the end of a stream.
	 * However, a HEADERS frame with the END_STREAM flag set can be followed by
	 * CONTINUATION frames on the same stream. Logically, the CONTINUATION frames
	 * are part of the HEADERS frame.
	 * </p>
	 */
	public boolean isEndOfStream;

	/**
	 * <h1>END_HEADERS</h1>
	 * <p>
	 * When set, bit 2 indicates that this frame contains an entire header block
	 * (Section 4.3) and is not followed by any CONTINUATION frames.
	 * 
	 * A HEADERS frame without the END_HEADERS flag set MUST be followed by a
	 * CONTINUATION frame for the same stream. A receiver MUST treat the receipt of
	 * any other type of frame or a frame on a different stream as a connection
	 * error (Section 5.4.1) of type PROTOCOL_ERROR.
	 * </p>
	 */
	public boolean isEndOfHeaders;


	/**
	 * <h1>PADDED</h1>
	 * <p>
	 * When set, bit 3 indicates that the Pad Length field 
	 * and any padding that it describes are present.
	 * </p>
	 */
	public boolean isPadded;


	/**
	 * <h1>PRIORITY</h1>
	 * <p>
	 * When set, bit 5 indicates that the Exclusive Flag (E), Stream Dependency, and
	 * Weight fields are present; see Section 5.3.
	 * </p>
	 */
	public boolean isPriorityDefined;

	/**
	 * Pad Length: An 8-bit field containing the length of the frame padding in
	 * units of octets. This field is only present if the PADDED flag is set
	 */
	public int paddingLength;

	/**
	 * E: A single-bit flag indicating that the stream dependency is exclusive (see
	 * Section 5.3). This field is only present if the PRIORITY flag is set.
	 */
	public boolean isExclusive;



	/**
	 * Stream Dependency: A 31-bit stream identifier for the stream that this stream
	 * depends on (see Section 5.3). This field is only present if the PRIORITY flag
	 * is set.
	 */
	public int streamDependency;

	/**
	 * Weight: An unsigned 8-bit integer representing a priority weight for the
	 * stream (see Section 5.3). Add one to the value to obtain a weight between 1
	 * and 256. This field is only present if the PRIORITY flag is set.
	 */
	public int weight;


	public HPACK_Data headersFragment;
	
	
	private boolean isPayloadSent = false;


	/**
	 * Constructor for <code>Http2Outbound</code>
	 */
	public SendFrame_HEADERS(Http2Outbound outbound, int streamIdentifier, HPACK_Data headersFragment) {
		super(outbound, streamIdentifier);
		this.headersFragment = headersFragment;
	}


	/**
	 * (outbound)
	 * @param paddingLength
	 */
	public void setPadding(int paddingLength) {
		this.isPadded = true;
		this.paddingLength = paddingLength;
	}


	/**
	 * (outbound)
	 * @param isExclusive
	 * @param weight
	 */
	public void setPriority(boolean isExclusive, int streamDependency, int weight) {
		this.isPriorityDefined = true;
		this.streamDependency = streamDependency;
		this.isExclusive = true;
		this.weight = weight;
	}



	@Override
	public void initializeHeader() {
		// recompute payload length before shipping
		int size = headersFragment.getIndex();
		if(isPadded) {
			size += 1+paddingLength;
		}
		if(isPriorityDefined) {
			size += 5;
		}
		payloadLength = size;

		/* <flags> */
		flags = 0x00;
		//The HEADERS frame defines the following flags:

		/* END_STREAM (0x1) */
		if(isEndOfStream) {
			flags |= 0x01;
		}

		/* END_HEADERS (0x4) */
		if(isEndOfHeaders) {
			flags |= 0x04;
		}

		/* PADDED (0x8) */
		if(isPadded) {
			flags |= 0x08;
		}

		/* PRIORITY (0x20) */
		if(isPriorityDefined) {
			flags |= 0x20;
		}
		/* </flags> */
	}


	@Override
	public int sendPayload(ByteBuffer buffer) {
		if(!isPayloadSent) {
			
			if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_BUFFER_SPACE; }

			// padding
			if(isPadded) {
				H2ByteUtilities.putUInt8(paddingLength, buffer);
			}

			// priority
			if(isPriorityDefined) {
				
				byte[] bytes = new byte[5];
				
				/* stream dependency */
				H2ByteUtilities.setUInt31(streamDependency, bytes, 0);
				
				/* is exclusive */
				if(isExclusive) { bytes[0] = (byte) (bytes[0] | 0x80); }
				
				/* weight */
				H2ByteUtilities.setUInt8(weight, bytes, 4);
				
				buffer.put(bytes);
				
			}

			buffer.put(headersFragment.getBytes(), 0, headersFragment.getIndex());
			
			if(isPadded) {
				buffer.put(new byte[paddingLength]);
			}
			
			
			isPayloadSent = true;
			if(isEndOfStream) { outbound.connection.onEndOfStreamSent(streamIdentifier); }
		}
		return MOVE_NEXT;
	}



}
