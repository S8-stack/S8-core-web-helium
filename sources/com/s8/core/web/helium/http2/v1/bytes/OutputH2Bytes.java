package com.s8.core.web.helium.http2.v1.bytes;

import java.nio.ByteBuffer;


/**
 * A type of Bytes array specialized for output (payload, header)
 * @author Pierre Convert
 */
public class OutputH2Bytes {
	
	private byte[] bytes;

	private int position;

	private int length;
	
	private boolean hasStalled = false;
	
	

	/**
	 * 
	 * @param bytes
	 */
	public OutputH2Bytes(byte[] bytes) {
		super();
		length = bytes.length;
		this.bytes = bytes;
		this.position = 0;
	}

	/**
	 * 
	 * @param buffer
	 */
	public void pushToBuffer(ByteBuffer buffer) {
		int n = Math.min(buffer.remaining(), length - position);
		buffer.put(bytes, position, n);
		position += n;
		
		hasStalled = n == 0;
	}

	
	/**
	 * 
	 * @return
	 */
	public boolean hasStalled() {
		return hasStalled;
	}

	
	/**
	 * 
	 * @return
	 */
	public boolean hasAllBeenPushed() {
		return position == length;
	}
	
	
}
