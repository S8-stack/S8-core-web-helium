package com.s8.core.web.helium.s3l;

import java.nio.ByteBuffer;

public class S3lUtilities {


	/**
	 * 
	 * @param networkBuffer
	 * @return
	 */
	public static long readUInt63(ByteBuffer networkBuffer) {

		byte[] keyIdBytes = new byte[8];
		networkBuffer.get(keyIdBytes);

		long keyIndex = 
				(keyIdBytes[0] & 0x7fL) << 56 | 
				(keyIdBytes[1] & 0xffL) << 48 | 
				(keyIdBytes[2] & 0xffL) << 40 | 
				(keyIdBytes[3] & 0xffL) << 32 | 
				(keyIdBytes[4] & 0xffL) << 24 | 
				(keyIdBytes[5] & 0xffL) << 16 | 
				(keyIdBytes[6] & 0xffL) << 8 | 
				(keyIdBytes[7] & 0xffL);

		return keyIndex;
	}

	

	/**
	 * 
	 * @param networkBuffer
	 * @return
	 */
	public static int readUInt24(ByteBuffer networkBuffer) {

		byte[] keyIdBytes = new byte[3];
		networkBuffer.get(keyIdBytes);

		int keyIndex = 
				(keyIdBytes[0] & 0xff) << 16 | 
				(keyIdBytes[1] & 0xff) << 8 | 
				(keyIdBytes[2] & 0xff);

		return keyIndex;
	}


	/**
	 * 
	 * @param networkBuffer
	 * @return
	 */
	public static int readUInt31(byte[] bytes, int offset) {

		return
				(bytes[offset + 0] & 0x7f) << 24 | 
				(bytes[offset + 1] & 0xff) << 16 | 
				(bytes[offset + 2] & 0xff) << 8 | 
				(bytes[offset + 3] & 0xff);
	}
	


	/**
	 * 
	 * @param networkBuffer
	 * @return
	 */
	public static long readUInt63(byte[] bytes, int offset) {

		return 
				(bytes[offset + 0] & 0x7fL) << 56 | 
				(bytes[offset + 1] & 0xffL) << 48 | 
				(bytes[offset + 2] & 0xffL) << 40 | 
				(bytes[offset + 3] & 0xffL) << 32 | 
				(bytes[offset + 4] & 0xffL) << 24 | 
				(bytes[offset + 5] & 0xffL) << 16 | 
				(bytes[offset + 6] & 0xffL) << 8 | 
				(bytes[offset + 7] & 0xffL);
	}
	
	

	/**
	 * 
	 * @param networkBuffer
	 * @param value
	 */
	public static void writeUInt63(ByteBuffer networkBuffer, long value) {
		byte[] keyIdBytes = new byte[8];
		keyIdBytes[0] = (byte) ((value >> 56) & 0x7fL);
		keyIdBytes[1] = (byte) ((value >> 48) & 0xffL);
		keyIdBytes[2] = (byte) ((value >> 40) & 0xffL);
		keyIdBytes[3] = (byte) ((value >> 32) & 0xffL);
		keyIdBytes[4] = (byte) ((value >> 24) & 0xffL);
		keyIdBytes[5] = (byte) ((value >> 16) & 0xffL);
		keyIdBytes[6] = (byte) ((value >> 8) & 0xffL);
		keyIdBytes[7] = (byte) (value & 0xffL);

		networkBuffer.put(keyIdBytes);
	}
	
	
	/**
	 * 
	 * @param networkBuffer
	 * @param value
	 */
	public static void writeUInt63(long value, byte[] bytes, int offset) {
		bytes[offset + 0] = (byte) ((value >> 56) & 0x7fL);
		bytes[offset + 1] = (byte) ((value >> 48) & 0xffL);
		bytes[offset + 2] = (byte) ((value >> 40) & 0xffL);
		bytes[offset + 3] = (byte) ((value >> 32) & 0xffL);
		bytes[offset + 4] = (byte) ((value >> 24) & 0xffL);
		bytes[offset + 5] = (byte) ((value >> 16) & 0xffL);
		bytes[offset + 6] = (byte) ((value >> 8) & 0xffL);
		bytes[offset + 7] = (byte) (value & 0xffL);
	}



	/**
	 * 
	 * @param networkBuffer
	 * @param value
	 */
	public static void writeUInt31(int value, byte[] bytes, int offset) {
		
		bytes[offset + 0] = (byte) ((value >> 24) & 0xffL);
		bytes[offset + 1] = (byte) ((value >> 16) & 0xffL);
		bytes[offset + 2] = (byte) ((value >> 8) & 0xffL);
		bytes[offset + 3] = (byte) (value & 0xffL);
		
	}


	
	/**
	 * 
	 * @param networkBuffer
	 * @param value
	 */
	public static void writeUInt24(ByteBuffer networkBuffer, long value) {
		byte[] keyIdBytes = new byte[3];
		keyIdBytes[0] = (byte) ((value >> 16) & 0xff);
		keyIdBytes[1] = (byte) ((value >> 8) & 0xff);
		keyIdBytes[2] = (byte) (value & 0xff);
		networkBuffer.put(keyIdBytes);
	}

}
