package com.s8.core.web.helium.http2.v2.arch.frames;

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
public class HTTP2_SETTINGS_Frame extends HTTP2_Frame {

	public final static byte CODE = 0x04;
	
	public final static int PARAMETER_LENGTH = 6;

}
