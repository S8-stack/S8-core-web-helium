package com.s8.core.web.helium.http2.v2.frames;

import com.s8.core.web.helium.http2.HTTP2_FrameType;

/**
 * HTTP2_Frame is a frame payload. Frame header has been decoded by the parser and relevant arguments
 * have been added to the HTTP2_Frame object.
 */
public abstract class HTTP2_Frame {

	/**
	 * Length: The length of the frame payload expressed as an unsigned
	 * 24-bit integer. Values greater than 2^14 (16,384) MUST NOT be
	 * sent unless the receiver has set a larger value for
	 * SETTINGS_MAX_FRAME_SIZE.
	 */
	public final static int DEFAULT_FRAME_LENGTH = 16384;
	
	
	
	public HTTP2_FrameHeader header;



	public HTTP2_Frame() {
		super();
	}

	
	public abstract HTTP2_FrameType getType();

	
}
