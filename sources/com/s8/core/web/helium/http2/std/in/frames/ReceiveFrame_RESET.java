package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.frames.HTTP2_RESET_Frame;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.streams.HTTP2_StreamState;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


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
public class ReceiveFrame_RESET extends ReceiveFramePayload {

	public int errorCode;

	private boolean isHeaderConsumed = false;

	private boolean isPayloadReceived = false;


	public ReceiveFrame_RESET(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound, header);
	}



	@Override
	public int read(ByteBuffer buffer) {
		if(!isHeaderConsumed) {

			/*
			 * RST_STREAM frames MUST be associated with a stream. If a RST_STREAM
			 * frame is received with a stream identifier of 0x0, the recipient MUST
			 * treat this as a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
			 */
			if(streamIdentifier == 0x00) {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}

			/* 
			 * A RST_STREAM frame with a length other than 4 octets MUST be treated
			 * as a connection error (Section 5.4.1) of type FRAME_SIZE_ERROR.
			 */
			if(payloadLength != HTTP2_RESET_Frame.PAYLOAD_LENGTH) {
				return THROW_ERROR | (HTTP2_Error.FRAME_SIZE_ERROR << 8);
			}

			isHeaderConsumed = true;
			isPayloadReceived = false;
		}

		if(!isPayloadReceived) {

			if(payloadLength > buffer.remaining()) {
				return STOP_AND_GET_MORE_NETWORK_BYTES;
			}

			byte[] bytes = new byte[payloadLength];
			buffer.get(bytes);

			errorCode = H2ByteUtilities.getUInt31(bytes, 0);	

			isPayloadReceived = true;


			boolean isVerbose = inbound.isVerbose();
			if(isVerbose) {
				System.out.println("[HTTP2_RESET_Frame]: streamIdentifier: "+streamIdentifier);
				System.out.println("[HTTP2_RESET_Frame]: error: "+HTTP2_Error.read(errorCode));
				LOG.record(DEBUG, ReceiveFrame_RESET.class, null, "HTTP2_RESET_Frame",
					"streamIdentifier: "+streamIdentifier,
					"error: "+HTTP2_Error.read(errorCode));
			}

			Http2Stream stream = inbound.connection.getStream(streamIdentifier);
			if(stream!=null) {
				
				/* Close that stream immediately, as expected by the norm */
				stream.setState(HTTP2_StreamState.CLOSED);
				return MOVE_NEXT;
			}
			else {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}
		}
		return MOVE_NEXT;
	}

}
