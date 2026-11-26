package com.s8.core.web.helium.rx;

import java.nio.ByteBuffer;

import javax.net.ssl.SSLSession;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeInbound;

/**
 * 
 * RxInbound MUST be protected from concurrent accesses (not thread-safe)
 * 
 */
public interface RxInbound extends HeInbound {

	/**
	 * Typical required NETWORK_INPUT_STARTING_CAPACITY is 16709. Instead, we add 
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = 17408;

	
	public String getName();
	
	/**
	 * UNSAFE
	 * @return
	 */
	public byte[] readNetworkBuffer();

	
	/**
	 * 
	 */
	public void receive();


	
	/**
	 * 
	 * @return
	 */
	public String composeBufferInfo();


	/**
	 * 
	 * @param consumer
	 * @return
	 */
	public ByteBuffer getNetworkBuffer();


	
	/**
	 * 
	 * @return
	 */
	public HeByteBufferInfo getBufferInfo();


	
	/**
	 * 
	 * 
	 * Compares <code>sessionProposedCapacity<code> with buffer's capacity. If
	 * buffer's capacity is smaller, returns a buffer with the proposed capacity. If
	 * it's equal or larger, returns a buffer with capacity twice the size of the
	 * initial one.
	 *
	 * @param sessionProposedCapacity - the minimum size of the new buffer, proposed
	 *                                by {@link SSLSession}.
	 * @return A new buffer with a larger capacity.
	 */
	public void increaseBufferCapacity(int nc);

	
	/**
	 * Test if the network buffer has remaining bytes
	 * @return
	 */
	public boolean hasRemaingNetworkBytes();

	
	/**
	 * clear all remaining bytes in the network buffer
	 * @return
	 */
	public byte[] purgeNetworkBytes();



}
