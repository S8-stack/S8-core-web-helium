package com.s8.core.web.helium.http2.v2.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_FrameType;
import com.s8.core.web.helium.http2.v2.H2ByteUtilities;
import com.s8.core.web.helium.http2.v2.HTTP2_Error;
import com.s8.core.web.helium.http2.v2.frames.HTTP2_FrameHeader;

class ReceiveFrameHeader extends Receive {

	private boolean isHeaderReceived = false;

	private HTTP2_FrameHeader header;

	public ReceiveFrameHeader(Http2Inbound inbound) {
		super(inbound);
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
			header.type = H2ByteUtilities.getUInt8(bytes, 3);
			// </type>

			// <flags>
			header.flags = bytes[4];
			// </flags>

			// <stream-identifier>
			header.streamIdentifier = H2ByteUtilities.getUInt31(bytes, 5);
			// </stream-identifier>

			isHeaderReceived = true;


			/* validate */

			if (header.length > inbound.getEndpointSettings().maxFrameSize) {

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
		}

		return MOVE_NEXT;
	}



	private Receive getNext() {


		switch (header.type) {

		case HTTP2_DATA_Frame.CODE:
			return new HTTP2_DATA_Frame();

		case HTTP2_HEADERS_Frame.CODE:
			return new HTTP2_HEADERS_Frame();

		case HTTP2_PRIORITY_Frame.CODE:
			return new HTTP2_PRIORITY_Frame();

		case HTTP2_RESET_Frame.CODE:
			return new HTTP2_RESET_Frame();

		case HTTP2_SETTINGS_Frame.CODE:
			return new HTTP2_SETTINGS_Frame();

		case HTTP2_PUSH_PROMISE_Frame.CODE:
			return new HTTP2_PUSH_PROMISE_Frame();

		case HTTP2_PING_Frame.CODE:
			return new HTTP2_PING_Frame();

		case HTTP2_GOAWAY_Frame.CODE:
			return new HTTP2_GOAWAY_Frame();

		case HTTP2_WINDOW_UPDATE_Frame.CODE:
			return new HTTP2_WINDOW_UPDATE_Frame();

		case HTTP2_CONTINUATION_Frame.CODE:
			return new HTTP2_CONTINUATION_Frame();

			// cannot match frame type, so stop here
		default:
			return null;

		}
	}



}
