package com.s8.core.web.helium.http2.std.in;

import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Inspired by <code>QxIOReactive</code>
 * 
 * @author pc
 *
 */
public abstract class ReceiveFunction {
	
	
	
	

	public final Http2Inbound inbound;
	

	
	public ReceiveFunction(Http2Inbound inbound) {
		super();
		this.inbound = inbound;
	}

	/**
	 * 
	 * @param buffer the byte buffer to be consumed
	 * @return the next ReactiveFunction to be play
	 * @throws IOException 
	 */
	public abstract int read(ByteBuffer buffer) throws IOException;
	
	
	public abstract ReceiveFunction getNextFunction() throws IOException;
	

	/**
	 * @return false if this function can run on an empty buffer (payload of zero byte)
	 */
	public boolean isRequiringBytes() { return true; }


	/**
	 * @return true if this function is in the middle of a frame
	 */
	public boolean isWithinFrame() { return false; }
	

}
