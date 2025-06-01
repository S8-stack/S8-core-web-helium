package com.s8.core.web.helium;

import java.nio.ByteBuffer;


/**
 * 
 */
public class HeByteBufferInfo {

	public final int remaining;
	
	public final int capacity;
	
	public final int position;
	
	public HeByteBufferInfo(ByteBuffer buffer) {
		super();
		this.position = buffer.position();
		this.remaining = buffer.remaining();
		this.capacity = buffer.capacity();
	}
	
}
