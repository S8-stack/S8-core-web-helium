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


	public default void resume() {
		receive();
		send();
	}

}
