package com.s8.core.web.helium.http2.bytes;

import java.nio.ByteBuffer;

/**
 * Accumulate bytes by auto-increasing underlying byte[] array length
 * 
 * @author pc
 *
 */
public class H2BytesBlock {

	private byte[] bytes;

	private int position;

	private int length;

	
	public H2BytesBlock() {
		super();
		initialize(64);
	}

	public H2BytesBlock(int length) {
		super();
		initialize(length);
	}

	public H2BytesBlock(byte[] bytes) {
		super();
		length = bytes.length;
		this.bytes = bytes;
		this.position = 0;
	}


	private void initialize(int length) {
		this.length = length;
		this.bytes = new byte[length];
		this.position = 0;
	}


	/**
	 * 
	 * @param delta
	 */
	public void extend(int delta) {
		int extendedLength = length+delta;
		byte[] extendedArray = new byte[extendedLength];
		for(int i=0; i<length; i++) {
			extendedArray[i] = bytes[i];
		}
		bytes = extendedArray;
		length = extendedLength;
	}


	public void push(byte b) {
		bytes[position] = b;
		position++;
	}
	
	



	/**
	 * <h2> /!\ No capacity checking before pushing </h2>
	 * Insert the bytes in the builder
	 * @param bytes
	 * @return
	 */
	public void push(byte[] bytes) {
		int nb = bytes.length;
		for(int i=0; i<nb; i++) {
			bytes[position+i] = bytes[i];
		}
		position+=nb;
	}


	/**
	 * write as much bytes as possible in the buffer 
	 * @param buffer
	 */
	public boolean pushToBuffer(ByteBuffer buffer) {
		int n = Math.min(buffer.remaining(), length-position);
		buffer.put(bytes, position, n);
		position+=n;
		return position==length;
	}


	/**
	 * 
	 * @param buffer
	 */
	public boolean pullFromBuffer(ByteBuffer buffer) {
		int nPullableBytes = Math.min(buffer.remaining(), length - position);
		buffer.get(bytes, position, nPullableBytes);
		position += nPullableBytes;
		return position == length;
	}


	public boolean isFilled() {
		return length==position;
	}




	/**
	 * 
	 * @param value
	 */
	public void putUInt31(int value) {
		bytes[position+0] = (byte) (0x7f & (value >> 24)); // high byte
		bytes[position+1] = (byte) (0xff & (value >> 16));
		bytes[position+2] = (byte) (0xff & (value >> 8));
		bytes[position+3] = (byte) (0xff & value); // low byte
		position += 4;
	}
	
	

	/**
	 * 
	 * @param value
	 */
	public void putUInt31(int value, boolean flag) {
		
		int highByte = 0x7f & (value >> 24);
		if(flag) { highByte = highByte | 0x80; };
		
		bytes[position+0] = (byte) highByte; // high byte
		bytes[position+1] = (byte) (0xff & (value >> 16));
		bytes[position+2] = (byte) (0xff & (value >> 8));
		bytes[position+3] = (byte) (0xff & value); // low byte
		position += 4;
	}

	
	
	/**
	 * 
	 * @param value
	 */
	public void putUInt24(int value) {
		bytes[position+0] = (byte) (0xff & (value >> 16));
		bytes[position+1] = (byte) (0xff & (value >> 8));
		bytes[position+2] = (byte) (0xff & value); // low byte
		position += 3;
	}



	public void putUInt15(int value) {
		bytes[position+0] = (byte) (0x7f & (value >> 8));
		bytes[position+1] = (byte) (0xff & value); // low byte
		position += 2;
	}

	public void putUInt8(int value) {
		bytes[position] = (byte) (value & 0xff);
		position++;		
	}



	public void putByte(byte b) {
		bytes[position] = b;
		position++;
	}

	
	/**
	 * 
	 * @param bytes the bytes array
	 * @param offset the offset to start reading on the argument bytes array
	 * @param length the length to be read on the bytes array
	 */
	public void putBytes(byte[] bytes, int offset, int length) {
		for(int i=0; i<length; i++) {
			this.bytes[position+i] = bytes[offset+i];
		}
		position += length;
	}


	
	public byte[] trim(int index) {
		int length = bytes.length-index;
		byte[] trimmedBytes = new byte[length];
		for(int i=0; i<length; i++) {
			trimmedBytes[i] = bytes[i+index];
		}
		return trimmedBytes;
	}
	
	
	public byte[] trim(int index, int length) {
		byte[] trimmedBytes = new byte[length];
		for(int i=0; i<length; i++) {
			trimmedBytes[i] = bytes[i+index];
		}
		return trimmedBytes;
	}


}
