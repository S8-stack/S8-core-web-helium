package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.frames.HTTP2_PING_Frame;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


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
public class ReceiveFrame_PING extends ReceiveFramePayload {


	/**
	 * When set, flag indicates that this PING frame is a PING response
	 */
	private boolean isAcknoledging;

	public byte[] data;
	

	private boolean isHeaderConsumed = false;
	
	private boolean isPayloadReceived = false;



	public ReceiveFrame_PING(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
	}
	

	@Override
	public int read(ByteBuffer buffer) {
		if(!isHeaderConsumed) {
			

			/*
			 * 	Receipt of a PING frame with a length field value other than 8 MUST
			 * be treated as a connection error (Section 5.4.1) of type FRAME_SIZE_ERROR.
			 */
			if(payloadLength != HTTP2_PING_Frame.PAYLOAD_LENGTH) { 
				return THROW_ERROR | (HTTP2_Error.FRAME_SIZE_ERROR << 8); 
			}


			/* <flags> */
			//The PING frame defines the following flags:

			/*
			 * ACK (0x1): When set, bit 0 indicates that this PING frame is a PING
			 */
			isAcknoledging = (flags & 0x1) == 0x1;


			/* </flags> */

			/*
			 * PING frames are not associated with any individual stream. If a PING
			 * frame is received with a stream identifier field value other than
			 * 0x0, the recipient MUST respond with a connection error 
			 * (Section 5.4.1) of type PROTOCOL_ERROR.
			 */
			if(streamIdentifier!=0x0) {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}
			
			isHeaderConsumed = true;
		}
		
		
		if(!isPayloadReceived) {
			
			if(payloadLength > buffer.remaining()) {
				return STOP_AND_GET_MORE_NETWORK_BYTES;
			}
			
			byte[] bytes = new byte[payloadLength];
			buffer.get(bytes);
			data = bytes;

			boolean isVerbose = inbound.isVerbose();
			if(isVerbose) {
				if(!isAcknoledging) {
					System.out.println("[HTTP2_PING] payload: "+new String(data));
					LOG.record(DEBUG, ReceiveFrame_PING.class, null, "HTTP2_PING", "payload: "+new String(data));
				}
				else {
					System.out.println("[HTTP2_PING] payload: none (acknoledging)");
					LOG.record(DEBUG, ReceiveFrame_PING.class, null, "HTTP2_PING", "payload: none (acknoledging)");
				}	
			}
			
			
			
			if(isVerbose) {
				System.out.println("[HTTP2_PING_Frame] :"+new String(data));
				LOG.record(DEBUG, ReceiveFrame_PING.class, null, "HTTP2_PING_Frame", new String(data));
			}
			/*
			 * PONG 
			 * -> Receivers of a PING frame that does not include an ACK flag MUST send a
			 * PING frame with the ACK flag set in response, with an identical payload. PING
			 * responses SHOULD be given higher priority than any other frame.
			 */
			if(!isAcknoledging) {
				int result = inbound.connection.onControlFrameReceived();
				if((result & 0xff) == THROW_ERROR) { return result; }
				inbound.getOutbound().sendFrame_PING(streamIdentifier, true, data);
			}
			
			isPayloadReceived = true;
		}
		
		return MOVE_NEXT;
	}



}
