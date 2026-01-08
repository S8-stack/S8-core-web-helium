package com.s8.core.web.helium.http2.v2.arch.frames;

/**
 * 
 * <h1>WINDOW_UPDATE</h1>
 * <p>
 * The WINDOW_UPDATE frame (type=0x8) is used to implement flow control; 
 * see Section 5.2 for an overview.
 * </p>
 * <p>
 * Flow control operates at two levels: on each individual stream and on 
 * the entire connection. Both types of flow control are hop by hop, that is, 
 * only between the two endpoints. Intermediaries do not forward WINDOW_UPDATE 
 * frames between dependent connections. However, throttling of data transfer 
 * by any receiver can indirectly cause the propagation of flow-control 
 * information toward the original sender. 
 * </p>
 * <p>
 * Flow control only applies to frames that are identified as being subject 
 * to flow control. Of the 
 * frame types defined in this document, this includes only DATA frames. 
 * Frames that are exempt from flow control MUST be accepted and processed, 
 * unless the receiver is unable to assign resources to handling the frame. 
 * A receiver MAY respond with a stream error (Section 5.4.2) or connection 
 * error (Section 5.4.1) of type FLOW_CONTROL_ERROR if it is unable to accept
 * a frame.
 * </p>
 * <pre>
 * +-+-------------------------------------------------------------+
 * |R| Window Size Increment (31)                                  |
 * +-+-------------------------------------------------------------+
 * Figure 14: WINDOW_UPDATE Payload Format
 * </pre>
 * @author pc
 *
 */
public class HTTP2_WINDOW_UPDATE_Frame extends HTTP2_Frame {

	public final static int CODE = 0x08;
	
	

	public final static int PAYLOAD_LENGTH = 4;
	
	
}
