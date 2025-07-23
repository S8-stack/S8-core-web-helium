package com.s8.core.web.helium.http2;

public class HTTP2_Preface {
	
public final static int LENGTH = 24;
	
	public final static byte[] BYTES = new byte[] {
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
