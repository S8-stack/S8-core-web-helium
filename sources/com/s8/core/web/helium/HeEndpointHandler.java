package com.s8.core.web.helium;

/**
 * 
 */
@FunctionalInterface
public interface HeEndpointHandler {

	
	/**
	 * 
	 * @param connection
	 * @return
	 * @throws HeException
	 */
	public abstract HeConnectionHandler createConnectionHandler(HeConnection connection) throws HeException;
}
