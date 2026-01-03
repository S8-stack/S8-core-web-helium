package com.s8.core.web.helium.http2;


/**
 * Protocol Syntax
 * 
 * 
 */
public class HTTP2 {
	
	
	
	/*
	 * The legal range for the increment to the flow-control window is 1 to
	 * 2^31-1 (2,147,483,647) octets.
	 */
	public final static long MAX_WINDOW_SIZE_INCREMENT = 2147483647L;
	
	

	/**
	 * Length: The length of the frame payload expressed as an unsigned
	 * 24-bit integer. Values greater than 2^14 (16,384) MUST NOT be
	 * sent unless the receiver has set a larger value for
	 * SETTINGS_MAX_FRAME_SIZE.
	 */
	public final static int DEFAULT_FRAME_LENGTH = 16384;


}
