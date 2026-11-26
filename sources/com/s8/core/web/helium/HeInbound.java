package com.s8.core.web.helium;

import java.nio.ByteBuffer;

import javax.net.ssl.SSLSession;

public interface HeInbound {

	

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
