package com.s8.core.web.helium;

import java.io.IOException;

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


	/**
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * @throws IOException
	 */
	public abstract void onRemotelyClosed();


	/**
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * Always assume that caster has closed at its level
	 * @param exception
	 * @throws IOException
	 */
	public abstract void onFailed(Exception exception);

	
}
