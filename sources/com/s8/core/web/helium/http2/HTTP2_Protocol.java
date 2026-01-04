package com.s8.core.web.helium.http2;


/**
 * Protocol Syntax
 * 
 * 
 */
public class HTTP2_Protocol {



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



	public final static int PREFACE_LENGTH = 24;

	public final static byte[] PREFACE_BYTES = new byte[] {
			(byte) 0x50, // 00
			(byte) 0x52, // 01
			(byte) 0x49, // 02
			(byte) 0x20, // 03
			(byte) 0x2a, // 04
			(byte) 0x20, // 05
			(byte) 0x48, // 06
			(byte) 0x54, // 07
			(byte) 0x54, // 08
			(byte) 0x50, // 09
			(byte) 0x2f, // 10
			(byte) 0x32, // 11
			(byte) 0x2e, // 12
			(byte) 0x30, // 13
			(byte) 0x0d, // 14
			(byte) 0x0a, // 15
			(byte) 0x0d, // 16
			(byte) 0x0a, // 17
			(byte) 0x53, // 18
			(byte) 0x4d, // 19
			(byte) 0x0d, // 20
			(byte) 0x0a, // 21
			(byte) 0x0d, // 22
			(byte) 0x0a  // 23
	};

}
