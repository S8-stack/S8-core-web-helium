package com.s8.core.web.helium.http2.v2.arch.frames;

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
public class HTTP2_PUSH_PROMISE_Frame extends HTTP2_Frame {

	public final static byte CODE = 0x05;

}
