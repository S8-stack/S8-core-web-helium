package com.s8.core.web.helium.http2.v2.arch.frames;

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
public class HTTP2_HEADERS_Frame extends HTTP2_Frame {

	public final static int CODE = 0x01;
}
