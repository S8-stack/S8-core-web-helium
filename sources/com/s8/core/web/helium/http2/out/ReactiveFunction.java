package com.s8.core.web.helium.http2.out;

import java.nio.ByteBuffer;

/**
 * Inspired by <code>QxIOReactive</code>
 * 
 * @author pc
 *
 */
abstract class ReactiveFunction {

	public final Http2Outbound outbound;
	
	
	/**
	 * has exhausted frames to be sent
	 */
	public final boolean hasExhaustedQueue;
	

	public ReactiveFunction(Http2Outbound outbound, boolean hasExhaustedQueue) {
		super();
		this.outbound = outbound;
		this.hasExhaustedQueue = hasExhaustedQueue;
	}

	/**
	 * 
	 * @param buffer the byte buffer to be consumed
	 * @return the next ReactiveFunction to be play
	 */
	public abstract ReactiveFunction apply(ByteBuffer buffer);

}
