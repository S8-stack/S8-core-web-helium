package com.s8.core.web.helium.http2.v2.arch.frames;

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
public class HTTP2_PING_Frame extends HTTP2_Frame {

	public final static byte CODE = 0x06;
	

	public final static int PAYLOAD_LENGTH = 8;

}
