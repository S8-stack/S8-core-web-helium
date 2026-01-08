package com.s8.core.web.helium.http2.v2.arch.frames;

/**
 * <h1>CONTINUATION</h1>
 * <p>
 * The CONTINUATION frame (type=0x9) is used to continue a sequence of
 *  header block fragments (Section 4.3). Any number of CONTINUATION frames 
 *  can be sent, as long as the preceding frame is on the same stream 
 *  and is a HEADERS, PUSH_PROMISE, or CONTINUATION frame without
 *  the END_HEADERS flag set.
 * </p>
 * <pre>
 *  +---------------------------------------------------------------+
 *  | Header Block Fragment (*) ...
 *  +---------------------------------------------------------------+
 *  Figure 15: CONTINUATION Frame Payload
 * </pre>
 * 
 * @author pc
 *
 */
public class HTTP2_CONTINUATION_Frame extends HTTP2_Frame {


	public final static int CODE = 0x09;


}
