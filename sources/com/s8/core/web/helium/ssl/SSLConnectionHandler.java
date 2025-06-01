package com.s8.core.web.helium.ssl;

/**
 *
 * 
 * 
 * @author pc
 */
public abstract class SSLConnectionHandler {


	public SSL_Connection sslConnection;

	public abstract void onBound();
	
	public abstract SSL_InboundHandler getInboundHandler();
	
	public abstract SSL_OutboundHandler getOutboundHandler();

	public abstract void initialize();

	

}
