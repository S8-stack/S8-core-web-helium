package com.s8.core.web.helium.http2.v2.out;

import java.nio.ByteBuffer;

/**
 * Inspired by <code>QxIOReactive</code>
 * 
 * @author pc
 *
 */
public abstract class Http2OutboundOperation {
	


	public final Http2Outbound outbound;
	
	
	

	public Http2OutboundOperation(Http2Outbound outbound) {
		super();
		this.outbound = outbound;
	}

	/**
	 * 
	 * @param buffer the byte buffer to be consumed
	 * @return the next ReactiveFunction to be play
	 */
	public abstract int process(ByteBuffer buffer);

	
}
