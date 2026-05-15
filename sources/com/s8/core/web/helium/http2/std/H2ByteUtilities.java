package com.s8.core.web.helium.http2.std;

import java.nio.ByteBuffer;

public class H2ByteUtilities {
	




	public static int getUInt31(byte[] bytes, int offset) {
		/*
		 * When packing signed bytes into an int, each byte needs to be masked off
		 * because it is sign-extended to 32 bits (rather than zero-extended) due to the
		 * arithmetic promotion rule (described in JLS, Conversions and Promotions).
		 */
		return (int) (
				(bytes[offset+0] & 0x7f) << 24 | 
				(bytes[offset+1] & 0xff) << 16 | 
				(bytes[offset+2] & 0xff) << 8 | 
				(bytes[offset+3] & 0xff));
	}


	
	public static void setUInt31(int value, byte[] bytes, int offset) {
		bytes[offset+0] = (byte) (0x7f & (value >> 24)); // high byte
		bytes[offset+1] = (byte) (0xff & (value >> 16));
		bytes[offset+2] = (byte) (0xff & (value >> 8));
		bytes[offset+3] = (byte) (0xff & value); // low byte
	}
	

	public static void putUInt31(int value, ByteBuffer buffer) {
		byte[] bytes = new byte[4];
		
		bytes[0] = (byte) (0x7f & (value >> 24)); // high byte
		bytes[1] = (byte) (0xff & (value >> 16));
		bytes[2] = (byte) (0xff & (value >> 8));
		bytes[3] = (byte) (0xff & value); // low byte
		
		buffer.put(bytes);
	}
	


	public static int getUInt24(byte[] bytes, int offset) {
		return (int) (
				(bytes[offset+0] & 0xff) << 16 | 
				(bytes[offset+1] & 0xff) << 8 | 
				(bytes[offset+2] & 0xff));
	}

	public static void setUInt24(int value, byte[] bytes, int index) {
		bytes[index+0] = (byte) (0xff & (value >> 16));
		bytes[index+1] = (byte) (0xff & (value >> 8));
		bytes[index+2] = (byte) (0xff & value); // low byte
	}


	public static short getUInt15(byte[] bytes, int index) {
		return (short) (
				(bytes[index+0] & 0x7f) << 8 | 
				(bytes[index+1] & 0xff));
	}


	public static void setUInt15(int value, byte[] bytes, int index) {
		bytes[index+0] = (byte) (0x7f & (value >> 8));
		bytes[index+1] = (byte) (0xff & value); // low byte
	}

	public static int getUInt8(byte[] bytes, int index) {
		return (0xff & bytes[index]);
	}


	public static void setUInt8(int value, byte[] bytes, int index) {
		bytes[index] = (byte) (value & 0xff);
	}
	
	public static void putUInt8(int value, ByteBuffer buffer) {
		buffer.put((byte) (value & 0xff));
	}


	public static byte getByte(byte[] bytes, int index) {
		return bytes[index];
	}

	public static void setByte(byte b, byte[] bytes, int index) {
		bytes[index] = b;
	}



}
