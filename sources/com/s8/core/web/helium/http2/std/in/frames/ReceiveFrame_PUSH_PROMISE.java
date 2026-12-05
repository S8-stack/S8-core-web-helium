package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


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
public class ReceiveFrame_PUSH_PROMISE extends ReceiveFramePayload {


	/**
	 * When set, indicates that this frame contains an entire header block 
	 * (Section 4.3) and is not followed by any CONTINUATION frames. 
	 * A PUSH_PROMISE frame without the END_HEADERS flag set MUST be 
	 * followed by a CONTINUATION frame for the same stream. A receiver MUST 
	 * treat the receipt of any other type of frame or a frame on a different 
	 * stream as a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
	 */
	public boolean isEndOfHeaders;


	/**
	 * When set, bit 3 indicates that the Pad Length field and any padding 
	 * that it describes are present.
	 */
	public boolean isPadded;


	/**
	 * An 8-bit field containing the length of the frame padding in units of octets. 
	 * This field is only present if the PADDED flag is set.
	 */
	public int paddingLength;


	/**
	 * An unsigned 31-bit integer that identifies the stream that is reserved by the 
	 * PUSH_PROMISE. The promised stream identifier MUST be a valid choice for the 
	 * next stream sent by the sender (see "new stream identifier" in Section 5.1.1).
	 */
	public int promisedStreamIdentifier;


	private boolean isHeaderConsumed = false;
	
	private boolean isPayloadReceived = false;


	public ReceiveFrame_PUSH_PROMISE(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
	}

	

	@Override
	public int read(ByteBuffer buffer) {
		if(!isHeaderConsumed) {
			
			/*
			 * The PUSH_PROMISE frame defines the following flags:
			 */

			// END_HEADERS (0x4)
			isEndOfHeaders = (flags & 0x04)==0x04;

			// PADDED (0x8): 
			isPadded = (flags & 0x08)==0x08;
			
			
			isHeaderConsumed = true;
		}
		
		
		if(!isPayloadReceived) {
			
			if(payloadLength > buffer.remaining()) {
				return STOP_AND_GET_MORE_NETWORK_BYTES;
			}
			
			byte[] bytes = new byte[payloadLength];
			buffer.get(bytes);

			int offset = 0;
			if(isPadded) {
				paddingLength = H2ByteUtilities.getUInt8(bytes, offset);
				offset+=1;
			}

			promisedStreamIdentifier = H2ByteUtilities.getUInt31(bytes, offset);
			offset+=4;

			int fragmentLength = payloadLength - offset - paddingLength;
			if(fragmentLength > 0) {
				HPACK_Data data = new HPACK_Data(bytes, offset, fragmentLength);
				if(inbound.isVerbose()) {
					System.out.print("Has data: " + data);
					LOG.record(DEBUG, ReceiveFrame_PUSH_PROMISE.class, null, "HTTP2_PUSH_PROMISE_Frame", "Has data: " + data);
				}
			}
			
			/* do nothing with the frame */
			
			isPayloadReceived = true;
		}
		return MOVE_NEXT;
	}

	

}
