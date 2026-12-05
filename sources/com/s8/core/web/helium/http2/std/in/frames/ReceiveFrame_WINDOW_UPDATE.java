package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_Protocol;
import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.frames.HTTP2_WINDOW_UPDATE_Frame;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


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
public class ReceiveFrame_WINDOW_UPDATE extends ReceiveFramePayload {

	
	public int windowSizeIncrement;
	
	

	private boolean isHeaderConsumed = false;

	private boolean isPayloadReceived = false;


	public ReceiveFrame_WINDOW_UPDATE(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
	}

	
	
	@Override
	public int read(ByteBuffer buffer) {
		
		if(!isHeaderConsumed) {

			/*
			 * A WINDOW_UPDATE frame with a length other than 4 octets MUST be 
			 * treated as a connection error (Section 5.4.1) of type FRAME_SIZE_ERROR.
			 */
			if(payloadLength != HTTP2_WINDOW_UPDATE_Frame.PAYLOAD_LENGTH) { 
				return THROW_ERROR | (HTTP2_Error.FRAME_SIZE_ERROR << 8); 
			}
			
			isHeaderConsumed = true;
		}
		
		
		if(!isPayloadReceived) {
			
			if(payloadLength > buffer.remaining()) {
				return STOP_AND_GET_MORE_NETWORK_BYTES;
			}

			byte[] bytes = new byte[payloadLength];
			buffer.get(bytes);
			
			windowSizeIncrement = H2ByteUtilities.getUInt31(bytes, 0);
			
			/*
			 * The legal range for the increment to the flow-control window is 1 to
			 * 2^31-1 (2,147,483,647) octets.
			 */
			if(windowSizeIncrement < 1 || windowSizeIncrement > HTTP2_Protocol.MAX_WINDOW_SIZE_INCREMENT) {
				return THROW_ERROR | ( HTTP2_Error.FLOW_CONTROL_ERROR << 8 );
			}

			/*
			 * 	A receiver MUST treat the receipt of a WINDOW_UPDATE frame with an
			 *  flow-control window increment of 0 as a stream error (Section 5.4.2)
			 *  of type PROTOCOL_ERROR; errors on the connection flow-control window
			 *  MUST be treated as a connection error (Section 5.4.1). 
			 */
			if(windowSizeIncrement==0) {
				return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8 );
			}

			/*
			 * The WINDOW_UPDATE frame can be specific to a stream or to the entire
			 * connection. In the former case, the frame’s stream identifier indicates 
			 * the affected stream; in the latter, the value "0" indicates that the 
			 * entire connection is the subject of the frame.
			 */


			/*
			 * A sender MUST NOT allow a flow-control window to exceed 2^31-1
			 * octets. If a sender receives a WINDOW_UPDATE that causes a 
			 * flow-control window to exceed this maximum, it MUST terminate 
			 * either the stream or the connection, as appropriate. 
			 * For streams, the sender sends a RST_STREAM with an error code 
			 * of FLOW_CONTROL_ERROR; for the connection, a GOAWAY frame with 
			 * an error code of FLOW_CONTROL_ERROR is sent.
			 */
			
			if(inbound.isVerbose()) {
				System.out.println("[HTTP2_WINDOW_UPDATE_Frame] windowSizeIncrement: " + windowSizeIncrement + " for stream="+ streamIdentifier);
				LOG.record(DEBUG, ReceiveFrame_WINDOW_UPDATE.class, null, "HTTP2_WINDOW_UPDATE_Frame", "windowSizeIncrement: " + windowSizeIncrement + " for stream="+ streamIdentifier);
			}
			
			/* update value */
			if(streamIdentifier == Http2Stream.CONNECTION_LEVEL_ID) {
				int tc = inbound.getOutbound().flowControl.updateWindowSize(windowSizeIncrement);
				if(tc != OK) { return tc; } /* send termination code if error */
			}
			else {
				Http2Stream stream = inbound.getEndpoint().getStream(streamIdentifier);
				if(stream != null) { 
					stream.updateWindowSize(windowSizeIncrement);
					
				}
			}
			
			isPayloadReceived = true;
		}
		
		return MOVE_NEXT;
		
	}

}
