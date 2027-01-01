package com.s8.core.web.helium;



/**
 * A base connection for lower layers
 */
public interface HeConnection {
	


	public void receive();
	
	
	public void send();
	
	
	public HeInbound getInbound();
	
	
	public HeOutbound getOutbound();


	public void close();


	/**
	 * Close this connection if {@link #disarmTimeout()} (or this method again) is
	 * not called within the delay. Meant to be armed while the peer owes something
	 * (first request, end of a frame, end of a body), so that silent or very slow
	 * peers do not hold resources forever.
	 * 
	 * @param delay in milliseconds (0 or less: no timeout)
	 */
	public default void armTimeout(long delay) { /* not supported by default */ }


	public default void disarmTimeout() { /* not supported by default */ }


	public default void resume() {
		receive();
		send();
	}

}
