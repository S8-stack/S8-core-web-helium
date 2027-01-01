package com.s8.core.web.helium.http2.std.in.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_CONTINUATION_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_DATA_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.frames.HTTP2_GOAWAY_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_HEADERS_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_PING_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_PRIORITY_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_PUSH_PROMISE_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_RESET_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_SETTINGS_Frame;
import com.s8.core.web.helium.http2.frames.HTTP2_WINDOW_UPDATE_Frame;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.in.ReceiveFunction;



public class ReceiveFrameHeader extends ReceiveFunction {

	private boolean isHeaderReceived = false;

	private HTTP2_FrameHeader header;
	
	private int assertedType = -1;
	

	public ReceiveFrameHeader(Http2Inbound inbound) {
		super(inbound);
	}
	
	
	public ReceiveFrameHeader(Http2Inbound inbound, int assertedType) {
		super(inbound);
		this.assertedType = assertedType;
	}
	

	@Override
	public int read(ByteBuffer buffer) {

		if (!isHeaderReceived) {

			if (buffer.remaining() < HTTP2_FrameHeader.FRAME_HEADER_LENGTH) {
				return STOP_AND_GET_MORE_NETWORK_BYTES;
			}

			/* Can not stall: once header parsing is launched, it has to complete */
			header = new HTTP2_FrameHeader();

			byte[] bytes = new byte[HTTP2_FrameHeader.FRAME_HEADER_LENGTH];
			buffer.get(bytes);

			// <length>
			header.length = H2ByteUtilities.getUInt24(bytes, 0);
			// </length>

			// <type>
			int type = H2ByteUtilities.getUInt8(bytes, 3);
			if(assertedType >= 0 && assertedType != type) {
				// send connection error
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}
			header.type = type;
			// </type>

			// <flags>
			header.flags = bytes[4];
			// </flags>

			// <stream-identifier>
			header.streamIdentifier = H2ByteUtilities.getUInt31(bytes, 5);
			// </stream-identifier>

			isHeaderReceived = true;


			/* validate */

			if (header.length > inbound.getOutbound().settings.getMaxFrameSize()) {

				/*
				 * An endpoint MUST send an error code of FRAME_SIZE_ERROR if a frame exceeds
				 * the size defined in SETTINGS_MAX_FRAME_SIZE, exceeds any limit defined for
				 * the frame type, or is too small to contain mandatory frame data. A frame size
				 * error in a frame that could alter the state of the entire connection MUST be
				 * treated as a connection error (Section 5.4.1);
				 */
				// send connection error
				return THROW_ERROR | (HTTP2_Error.FRAME_SIZE_ERROR << 8);
			}

			/*
			 * RFC 7540/6.2: a HEADERS frame without the END_HEADERS flag set MUST be followed
			 * by a CONTINUATION frame, and by nothing else
			 */
			if(inbound.isHeaderBlockOpen() != (type == HTTP2_CONTINUATION_Frame.CODE)) {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}

			/* RFC 7540/8.2: a client cannot push */
			if(type == HTTP2_PUSH_PROMISE_Frame.CODE && inbound.connection.isServerSide()) {
				return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
			}
		}

		return MOVE_NEXT;
	}



	@Override
	public ReceiveFunction getNextFunction() throws IOException {


		switch (header.type) {

		case HTTP2_DATA_Frame.CODE:return new ReceiveFrame_DATA(inbound, header);

		case HTTP2_HEADERS_Frame.CODE: return new ReceiveFrame_HEADERS(inbound, header);

		case HTTP2_PRIORITY_Frame.CODE: return new ReceiveFrame_PRIORITY(inbound, header);

		case HTTP2_RESET_Frame.CODE: return new ReceiveFrame_RESET(inbound, header);

		case HTTP2_SETTINGS_Frame.CODE: return new ReceiveFrame_SETTINGS(inbound, header);

		case HTTP2_PUSH_PROMISE_Frame.CODE: return new ReceiveFrame_PUSH_PROMISE(inbound, header);

		case HTTP2_PING_Frame.CODE: return new ReceiveFrame_PING(inbound, header);

		case HTTP2_GOAWAY_Frame.CODE: return new ReceiveFrame_GOAWAY(inbound, header);

		case HTTP2_WINDOW_UPDATE_Frame.CODE: return new ReceiveFrame_WINDOW_UPDATE(inbound, header);

		case HTTP2_CONTINUATION_Frame.CODE: return new ReceiveFrame_CONTINUATION(inbound, header);

		// cannot match frame type, so stop here
		default: throw new IOException("Failed to find FRAME type for code : "+header.type);
		}
	}



}
