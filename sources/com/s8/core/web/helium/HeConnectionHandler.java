package com.s8.core.web.helium;

/**
 * A base connection handler for lower layers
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
