package com.s8.core.web.helium;

import com.s8.core.arch.silicon.Event;

/**
 * 
 */
public interface HeEndpoint {

	
	public abstract void bindHandler(HeEndpointHandler handler);
	

	public abstract void start() throws Exception;


	public abstract void stop(Event stopping) throws Exception;


	public abstract String getName();

}
