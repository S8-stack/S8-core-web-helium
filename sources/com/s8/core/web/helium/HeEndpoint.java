package com.s8.core.web.helium;

import com.s8.core.arch.silicon.SiEventListener;

/**
 * 
 */
public interface HeEndpoint {

	
	public abstract void bindHandler(HeEndpointHandler handler);
	

	public abstract void start() throws Exception;


	public abstract void stop(SiEventListener onStopped) throws Exception;


	public abstract String getName();

}
