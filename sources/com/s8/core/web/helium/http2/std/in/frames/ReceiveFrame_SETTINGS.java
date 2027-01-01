package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.frames.HTTP2_SETTINGS_Frame;
import com.s8.core.web.helium.http2.settings.Http2SettingsEntry;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.InternalMessage;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_SETTINGS;


/**
 * <h1>SETTINGS</h1>
 * <p>
 * [RFC 7540 / 6.5]
 * </p>
 * <p>
 * The SETTINGS frame (type=0x4) conveys configuration parameters that affect
 * how endpoints communicate, such as preferences and constraints on peer
 * behavior. The SETTINGS frame is also used to acknowledge the receipt of those
 * parameters. Individually, a SETTINGS parameter can also be referred to as a
 * "setting".
 * </p>
 * <p>
 * 6.5.1. SETTINGS Format The payload of a SETTINGS frame consists of zero or
 * more parameters, each consisting of an unsigned 16-bit setting identifier and
 * an unsigned 32-bit value.
 * </p>
 * <pre>

    +-------------------------------+
    |       Identifier (16)         |
    +-------------------------------+-------------------------------+
    |                        Value (32)                             |
    +---------------------------------------------------------------+

                         Figure 10: Setting Format
 * </pre>
 * <p>
 * SETTINGS parameters are not negotiated; they describe characteristics of the
 * sending peer, which are used by the receiving peer. Different values for the
 * same parameter can be advertised by each peer. For example, a client might
 * set a high initial flow-control window, whereas a server might set a lower
 * value to conserve resources.
 * </p>
 * <p>
 * A SETTINGS frame MUST be sent by both endpoints at the start of a connection
 * and MAY be sent at any other time by either endpoint over the lifetime of the
 * connection. Implementations MUST support all of the parameters defined by
 * this specification.
 * </p>
 * <p>
 * Each parameter in a SETTINGS frame replaces any existing value for that
 * parameter. Parameters are processed in the order in which they appear, and a
 * receiver of a SETTINGS frame does not need to maintain any state other than
 * the current value of its parameters. Therefore, the value of a SETTINGS
 * parameter is the last value that is seen by a receiver.
 * </p>
 * 
 * @author pc
 *
 */
public class ReceiveFrame_SETTINGS extends ReceiveFramePayload {

	private boolean isAcknoledging;

	public Http2SettingsEntry[] entries;
	
	

	private boolean isHeaderConsumed = false;

	private boolean isPayloadReceived = false;

	
	public ReceiveFrame_SETTINGS(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
	}
	
	
	@Override
	public int read(ByteBuffer buffer) {
		
		if(!isHeaderConsumed) {
			
			/*
			 * SETTINGS frames always apply to a connection, never a single stream. The stream 
			 * identifier for a SETTINGS frame MUST be zero (0x0). If an endpoint receives a SETTINGS 
			 * frame whose stream identifier field is anything other than 0x0, the endpoint MUST 
			 * respond with a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
			 */
			if(streamIdentifier!=0x00) {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}

			/* SETTINGS parameters are acknowledged by the receiving peer. To
			 enable this, the SETTINGS frame defines the following flag:
			 ACK (0x1): When set, bit 0 indicates that this frame acknowledges
			 receipt and application of the peer’s SETTINGS frame.
			 */
			isAcknoledging = (flags & 0x01)==0x01;


			if(isAcknoledging) {
				/*
				 * When this bit is set, the payload of the SETTINGS frame MUST be empty.
				 * Receipt of a SETTINGS frame with the ACK flag set and a length
				 * field value other than 0 MUST be treated as a connection error
				 * (Section 5.4.1) of type FRAME_SIZE_ERROR. For more information,
				 * see Section 6.5.3 ("Settings Synchronization").
				 */
				if(payloadLength!=0) {
					return THROW_ERROR | (HTTP2_Error.FRAME_SIZE_ERROR << 8);
				}
			}
			else {
				/*
				 * A SETTINGS frame with a length other than a multiple of 6 octets MUST be treated 
				 * as a connection error (Section 5.4.1) of type FRAME_SIZE_ERROR.
				 */
				if(payloadLength % HTTP2_SETTINGS_Frame.PARAMETER_LENGTH != 0) {
					return THROW_ERROR | (HTTP2_Error.FRAME_SIZE_ERROR << 8);
				}
			}	

			/*
			 * The SETTINGS frame affects connection state. A badly formed or
			 * incomplete SETTINGS frame MUST be treated as a connection error
			 * (Section 5.4.1) of type PROTOCOL_ERROR.
			 */
			// TODO : Don't know yet how to implement "badly formed" detection...
			
			isHeaderConsumed = true;
		}
		
		if(!isPayloadReceived) {
			
			if(payloadLength > buffer.remaining()) {
				return STOP_AND_GET_MORE_NETWORK_BYTES;
			}

			byte[] bytes = new byte[payloadLength];
			buffer.get(bytes);
			
			if(!isAcknoledging) {
				/*
				 * Most values in SETTINGS benefit from or require an understanding of when
				 * the peer has received and applied the changed parameter values. In order to
				 * provide such synchronization timepoints, the recipient of a SETTINGS frame in
				 * which the ACK flag is not set MUST apply the updated parameters as soon as
				 * possible upon receipt. The values in the SETTINGS frame MUST be processed in
				 * the order they appear, with no other frame processing between values.
				 * Unsupported parameters MUST be ignored. Once all values have been processed,
				 * the recipient MUST immediately emit a SETTINGS frame with the ACK flag set.
				 * Upon receiving a SETTINGS frame with the ACK flag set, the sender of the
				 * altered parameters can rely on the setting having been applied.
				 * 
				 * If the sender of a SETTINGS frame does not receive an acknowledgement within
				 * a reasonable amount of time, it MAY issue a connection error (Section 5.4.1)
				 * of type SETTINGS_TIMEOUT.
				 * 
				 */
				
				int nbSettings = payloadLength / HTTP2_SETTINGS_Frame.PARAMETER_LENGTH;
				entries = new Http2SettingsEntry[nbSettings];
				int offset=0;
				for(int index=0; index<nbSettings; index++) {
					
					

					/**
					 * /!\ Implementation restriction on the norm: only support 15-bits int rather
					 * than uint16 as specified. Since settings code do not exceed 8-bits
					 * capabilities, not a problem.
					 */
					short code = H2ByteUtilities.getUInt15(bytes, offset);

					/**
					 * /!\ Implementation restriction on the norm: only support 31-bits int rather
					 * than uint32 as specified. Since settings values tends do not exceed 16-bits
					 * capabilities, not seen as a problem.
					 */
					int value = H2ByteUtilities.getUInt31(bytes, offset + 2);

					
					/**
					 * inbound settings represent the settings of the other endpoint
					 */
					if(!isAcknoledging) {
						int result = inbound.settings.set(code, value);
						if(result != HTTP2_Error.NO_ERROR) { return InternalMessage.THROW_ERROR | (result << 8); }
					}
					
					offset += HTTP2_SETTINGS_Frame.PARAMETER_LENGTH;
				}
			}
			
			if(!isAcknoledging) {
				
				// acknowledge
				/*
				HTTP2_SETTINGS_Frame acknowledgingFrame = new HTTP2_SETTINGS_Frame();
				acknowledgingFrame.isAcknoledging = true;
				//inbound.connection.send(acknowledgingFrame);
				*/
				int result = inbound.connection.onControlFrameReceived();
				if((result & 0xff) == InternalMessage.THROW_ERROR) { return result; }
				Http2Outbound outbound = inbound.getOutbound();
				outbound.pushOp(SendFrame_SETTINGS.acknoledge(outbound, streamIdentifier));
			}
			
			isPayloadReceived = true;
		}
		
		return MOVE_NEXT;
	}
	
	
}
