package com.s8.core.web.helium.http2.std.out.frames;


import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_BUFFER_SPACE;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_PUSH_PROMISE_Frame;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

/**
 * <h1>PUSH_PROMISE</h1>
 * <p>
 * [RFC-7540 / 6.6] The PUSH_PROMISE frame (type=0x5) is used to notify the peer
 * endpoint in advance of streams the sender intends to initiate. The
 * PUSH_PROMISE frame includes the unsigned 31-bit identifier of the stream the
 * endpoint plans to create along with a set of headers that provide additional
 * context for the stream. Section 8.2 contains a thorough description of the
 * use of PUSH_PROMISE frames.
 * </p>
 * 
 * <pre>

    +---------------+
    |Pad Length? (8)|
    +-+-------------+-----------------------------------------------+
    |R|                  Promised Stream ID (31)                    |
    +-+-----------------------------+-------------------------------+
    |                   Header Block Fragment (*)                 ...
    +---------------------------------------------------------------+
    |                           Padding (*)                       ...
    +---------------------------------------------------------------+

                  Figure 11: PUSH_PROMISE Payload Format
 * 
 * </pre>
 * <p>
 * The PUSH_PROMISE frame payload has the following fields:
 * 
 * Pad Length: An 8-bit field containing the length of the frame padding in
 * units of octets. This field is only present if the PADDED flag is set.
 * 
 * R: A single reserved bit.
 * 
 * Promised Stream ID: An unsigned 31-bit integer that identifies the stream
 * that is reserved by the PUSH_PROMISE. The promised stream identifier MUST be
 * a valid choice for the next stream sent by the sender (see "new stream
 * identifier" in Section 5.1.1).
 * 
 * Header Block Fragment: A header block fragment (Section 4.3) containing
 * request header fields.
 * 
 * Padding: Padding octets.
 * </p>
 * 
 * @author pc
 *
 */
public class SendFrame_PUSH_PROMISE extends SendFrame {


	/**
	 * When set, indicates that this frame contains an entire header block 
	 * (Section 4.3) and is not followed by any CONTINUATION frames. 
	 * A PUSH_PROMISE frame without the END_HEADERS flag set MUST be 
	 * followed by a CONTINUATION frame for the same stream. A receiver MUST 
	 * treat the receipt of any other type of frame or a frame on a different 
	 * stream as a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
	 */
	public final boolean isEndOfHeaders;


	/**
	 * When set, bit 3 indicates that the Pad Length field and any padding 
	 * that it describes are present.
	 */
	public final boolean isPadded;


	/**
	 * An 8-bit field containing the length of the frame padding in units of octets. 
	 * This field is only present if the PADDED flag is set.
	 */
	public final int paddingLength;


	/**
	 * An unsigned 31-bit integer that identifies the stream that is reserved by the 
	 * PUSH_PROMISE. The promised stream identifier MUST be a valid choice for the 
	 * next stream sent by the sender (see "new stream identifier" in Section 5.1.1).
	 */
	public final int promisedStreamIdentifier;



	/**
	 * header data
	 */
	public final HPACK_Data data;

	
	private boolean isPayloadSent = false;


	public SendFrame_PUSH_PROMISE(Http2Outbound outbound, int streamIdentifier, boolean isEndOfHeaders, int promisedStreamIdentifier, HPACK_Data data) {
		super(outbound, streamIdentifier);
		
		
		this.isEndOfHeaders = isEndOfHeaders;
		this.isPadded = false;
		this.paddingLength = 0;
		this.promisedStreamIdentifier = promisedStreamIdentifier;
		this.data = data;
	}
	
	public SendFrame_PUSH_PROMISE(Http2Outbound outbound, int streamIdentifier, boolean isEndOfHeaders, boolean isPadded, int paddingLength, int promisedStreamIdentifier, HPACK_Data data) {
		super(outbound, streamIdentifier);
		
		
		this.isEndOfHeaders = isEndOfHeaders;
		this.isPadded = isPadded;
		this.paddingLength = paddingLength;
		this.promisedStreamIdentifier = promisedStreamIdentifier;
		this.data = data;
	}
	

	@Override
	public int getType() {
		return HTTP2_PUSH_PROMISE_Frame.CODE;
	}
	

	@Override
	public void initializeHeader() {
		
		payloadLength = 8 + data.getIndex();
		
		if(isPadded) {
			payloadLength += 1 + paddingLength;
		}
		
		/*
		 * The PUSH_PROMISE frame defines the following flags:
		 */

		flags = 0x00;
		
		// END_HEADERS (0x4)
		if(isEndOfHeaders) {
			flags |= 0x04;
		}

		// PADDED (0x8):
		if(isPadded) {
			flags |= 0x08;
		}
	}

	@Override
	public int sendPayload(ByteBuffer buffer) {
		
		if(!isPayloadSent) {
			
			if(buffer.remaining() < payloadLength) {
				return STOP_AND_GET_MORE_BUFFER_SPACE;
			}
			
			if(isPadded) {
				H2ByteUtilities.putUInt8(paddingLength, buffer);
			}
			
			H2ByteUtilities.putUInt31(promisedStreamIdentifier, buffer);
			
			buffer.put(data.getBytes(), 0, data.getIndex());
			
			isPayloadSent = true;
		}
		return MOVE_NEXT;
	}
	

}
