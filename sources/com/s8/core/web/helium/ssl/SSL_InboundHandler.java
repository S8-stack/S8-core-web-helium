package com.s8.core.web.helium.ssl;

/**
 * Inbound part of the SSL_Endpoint
 * 
 * @author pc
 *
 */
public abstract class SSL_InboundHandler {


	public SSL_Inbound inbound;


	
	public abstract void onBound();
	
	protected abstract void initialize();

	
	
	/**
	 * 
	 */
	public abstract void onReinitializing();

	
	public abstract void onReceived();


	
}
