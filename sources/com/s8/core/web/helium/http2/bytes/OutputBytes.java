package com.s8.core.web.helium.http2.bytes;

import java.nio.ByteBuffer;

public class OutputBytes {
	
	private byte[] bytes;

	private int position;

	private int length;
	
	private boolean hasStalled = false;
	
	

	public OutputBytes(byte[] bytes) {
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

	public boolean hasStalled() {
		return hasStalled;
	}

	public boolean hasAllBeenPushed() {
		return position == length;
	}
	
	
}
