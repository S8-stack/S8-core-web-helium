package com.s8.core.web.helium.http2.v2.out.frames;

import static com.s8.core.web.helium.http2.v2.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.v2.InternalMessage.STOP_AND_GET_MORE_BUFFER_SPACE;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v2.arch.frames.HTTP2_SETTINGS_Frame;
import com.s8.core.web.helium.http2.v2.arch.settings.Http2SettingsEntry;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;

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
public class SendFrame_SETTINGS extends SendFrame {

	@Override
	public int getType() {
		return HTTP2_SETTINGS_Frame.CODE;
	}
	

	public static SendFrame_SETTINGS transmit(Http2Outbound outbound, int streamIdentifier, Http2SettingsEntry[] entries) {
		return new SendFrame_SETTINGS(outbound, streamIdentifier, entries, false);
	}
	
	public static SendFrame_SETTINGS acknoledge(Http2Outbound outbound, int streamIdentifier) {
		return new SendFrame_SETTINGS(outbound, streamIdentifier, null, true);
	}
	

	public boolean isAcknoledging;

	public final Http2SettingsEntry[] entries;
	
	private boolean isPayloadSent = false;
	
	
	
	private SendFrame_SETTINGS(Http2Outbound outbound, int streamIdentifier, Http2SettingsEntry[] entries, boolean isAcknoledging) {
		super(outbound, streamIdentifier);
		this.entries = entries;
		this.isAcknoledging = isAcknoledging;
	}
	

	@Override
	public void initializeHeader() {
	
		payloadLength = 0;
		if(entries!=null) {
			payloadLength += entries.length * HTTP2_SETTINGS_Frame.PARAMETER_LENGTH;			
		}

		/* SETTINGS parameters are acknowledged by the receiving peer. To
		 enable this, the SETTINGS frame defines the following flag:
		 ACK (0x1): When set, bit 0 indicates that this frame acknowledges
		 receipt and application of the peer’s SETTINGS frame.
		 */
		flags = 0x00;
		if(isAcknoledging) {
			flags |= 0x01;	
		}
	}

	@Override
	public int sendPayload(ByteBuffer buffer) {	
		if(!isPayloadSent) {
			
			if(entries!=null) {
				if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_BUFFER_SPACE; }
				
				byte[] bytes = new byte[payloadLength];
				int nbSettings = entries.length;
				int offset=0;
				for(int index=0; index<nbSettings; index++) {
					entries[index].compose(bytes, offset);
					offset += HTTP2_SETTINGS_Frame.PARAMETER_LENGTH;
				}
				
				buffer.put(bytes);
			}
			
			isPayloadSent = true;
		}
		return MOVE_NEXT;
	}


}
