package com.s8.core.web.helium;

/**
 * 
 */
public interface HeConnectionHandler {
	


	public abstract void initialize();
	
	public abstract HeInboundHandler getInboundHandler();
	
	public abstract HeOutboundHandler getOutboundHandler();


	/**
	 * 
	 */
	public abstract void onBound();

	
	
}
