package com.s8.core.web.helium.rx;

import javax.net.ssl.SSLSession;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.utilities.ByteBufferFunction;



/**
 * 
 * RxOutbound MUST be protected from concurrent accesses (not thread-safe)
 * 
 */
public interface RxOutbound {
	

	/**
	 * Typical required NETWORK_INPUT_STARTING_CAPACITY is 16709. Instead, we add 
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = 17408;
	
	

	public void writeNetworkBuffer(byte[] bytes);

	public String getName();


	/**
	 * 
	 * @param consumer
	 * @return
	 */
	public <R, E extends Exception> R accessNetworkBuffer(ByteBufferFunction<R, E> func) throws E;

	
	public int getNetworkBufferPosition();

	public HeByteBufferInfo getNetworkBufferInfo();

	public String composeBufferInfo();

	/**
	 * Compares <code>sessionProposedCapacity<code> with buffer's capacity. If
	 * buffer's capacity is smaller, returns a buffer with the proposed capacity. If
	 * it's equal or larger, returns a buffer with capacity twice the size of the
	 * initial one.
	 *
	 * @param buffer                  - the buffer to be enlarged.
	 * @param sessionProposedCapacity - the minimum size of the new buffer, proposed
	 *                                by {@link SSLSession}.
	 * @return A new buffer with a larger capacity.
	 */
	public void increaseNetworkBufferCapacity(int nc);

	
	/**
	 * 
	 */
	public void send();

	
	/**
	 * if there is actually new bytes, send them
	 */
	public void flush();


}
