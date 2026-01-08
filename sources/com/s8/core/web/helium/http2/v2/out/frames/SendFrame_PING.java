package com.s8.core.web.helium.http2.v2.out.frames;


import static com.s8.core.web.helium.http2.v2.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v2.arch.frames.HTTP2_PING_Frame;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;

/**
 * <p>
 * The PING frame (type=0x6) is a mechanism for measuring a minimal
 * round-trip time from the sender, as well as determining whether an 
 * idle connection is still functional. PING frames can be sent from 
 * any endpoint.</p>
 * </p>
 * <pre>
 * +---------------------------------------------------------------+
 * | Opaque Data (64) 											   |
 * +---------------------------------------------------------------+
 * Figure 12: PING Payload Format
 * </pre>
 * <p>
 * In addition to the frame header, PING frames MUST contain 8 octets of
 * opaque data in the payload. A sender can include any value it
 * chooses and use those octets in any fashion.
 * </p>
 * @author pc
 *
 */
public class SendFrame_PING extends SendFrame {

	/**
	 * When set, flag indicates that this PING frame is a PING response
	 */
	public final boolean isAcknoledging;

	public final byte[] data;

	private boolean isPayloadSent;


	public SendFrame_PING(Http2Outbound outbound, int streamIdentifier, boolean isAcknoledging, byte[] data) {
		super(outbound, streamIdentifier);
		this.isAcknoledging = isAcknoledging;
		this.data = data;
	}
	

	@Override
	public int getType() {
		return HTTP2_PING_Frame.CODE;
	}

	@Override
	public void initializeHeader() {
		
		/*
		 * 	Receipt of a PING frame with a length field value other than 8 MUST
		 * be treated as a connection error (Section 5.4.1) of type FRAME_SIZE_ERROR.
		 */
		payloadLength = HTTP2_PING_Frame.PAYLOAD_LENGTH; 
				
		/* <flags> */
		flags = 0x00;
		//The PING frame defines the following flags:

		/*
		 * ACK (0x1): When set, bit 0 indicates that this PING frame is a PING
		 */
		if(isAcknoledging) {
			flags |= 0x1;
		}

		/* </flags> */
	}


	@Override
	public int sendPayload(ByteBuffer buffer) {
		if(!isPayloadSent) {

			if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_BUFFER_SPACE; }

			buffer.put(data);

			isPayloadSent = true;
		}
		return MOVE_NEXT;
	}


}
