package com.s8.core.web.helium.http2.v2.out.frames;


import static com.s8.core.web.helium.http2.v2.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v2.H2ByteUtilities;
import com.s8.core.web.helium.http2.v2.arch.frames.HTTP2_RESET_Frame;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;

/**
 * <h1>RST_STREAM</h1>
 * <p>
 * [from RFC-7540 / 6.4]
 * </p>
 * <p>
 * The RST_STREAM frame (type=0x3) allows for immediate termination of a stream.
 * RST_STREAM is sent to request cancellation of a stream or to indicate that an
 * error condition has occurred.
 * </p>
 * <pre>
  +---------------------------------------------------------------+
  |                        Error Code (32)                        |
  +---------------------------------------------------------------+

                  Figure 9: RST_STREAM Frame Payload
 * </pre>
 * <p>
 * The RST_STREAM frame contains a single unsigned, 32-bit integer identifying
 * the error code (Section 7). The error code indicates why the stream is being
 * terminated.
 * 
 * The RST_STREAM frame does not define any flags.
 * 
 * The RST_STREAM frame fully terminates the referenced stream and causes it to
 * enter the "closed" state. After receiving a RST_STREAM on a stream, the
 * receiver MUST NOT send additional frames for that stream, with the exception
 * of PRIORITY. However, after sending the RST_STREAM, the sending endpoint MUST
 * be prepared to receive and process additional frames sent on the stream that
 * might have been sent by the peer prior to the arrival of the RST_STREAM.
 * 
 * RST_STREAM frames MUST be associated with a stream. If a RST_STREAM frame is
 * received with a stream identifier of 0x0, the recipient MUST treat this as a
 * connection error (Section 5.4.1) of type PROTOCOL_ERROR.
 * 
 * RST_STREAM frames MUST NOT be sent for a stream in the "idle" state. If a
 * RST_STREAM frame identifying an idle stream is received, the recipient MUST
 * treat this as a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
 * 
 * A RST_STREAM frame with a length other than 4 octets MUST be treated as a
 * connection error (Section 5.4.1) of type FRAME_SIZE_ERROR.
 * </p>
 * 
 * @author pc
 *
 */
public class SendFrame_RESET extends SendFrame {


	public final int errorCode;

	
	
	private boolean isPayloadSent = false;

	/**
	 * 
	 * @param connection
	 * @param payloadLength
	 * @param flags
	 * @param streamIdentifier
	 */
	public SendFrame_RESET(Http2Outbound outbound, int streamIdentifier, int errorCode) {
		super(outbound, streamIdentifier);
		this.errorCode = errorCode;
	}

	
	@Override
	public int getType() {
		return HTTP2_RESET_Frame.CODE;
	}
	

	@Override
	public void initializeHeader() {
		
		payloadLength = HTTP2_RESET_Frame.PAYLOAD_LENGTH;
		
		flags = (byte) 0x00;
		
	}



	@Override
	public int sendPayload(ByteBuffer buffer) {
		if(!isPayloadSent) {
			
			if(buffer.remaining() < payloadLength) {
				return STOP_AND_GET_MORE_BUFFER_SPACE;
			}
			
			H2ByteUtilities.putUInt31(errorCode, buffer);
			
			isPayloadSent = true;
		}
		return MOVE_NEXT;
	}



}
