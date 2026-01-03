package com.s8.core.web.helium.http2.v1.in;

import java.nio.ByteBuffer;

/**
 * Inspired by <code>QxIOReactive</code>
 * 
 * @author pc
 *
 */
abstract class ReactiveFunction {

	public final Http2Inbound inbound;

	public ReactiveFunction(Http2Inbound inbound) {
		super();
		this.inbound = inbound;
	}

	/**
	 * 
	 * @param buffer the byte buffer to be consumed
	 * @return the next ReactiveFunction to be play
	 */
	public abstract ReactiveFunction apply(ByteBuffer buffer);

}
