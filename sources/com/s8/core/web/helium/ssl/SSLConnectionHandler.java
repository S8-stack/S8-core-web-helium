package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

/**
 *
 * 
 * 
 * @author pc
 */
public abstract class SSLConnectionHandler {


	public SslConnection sslConnection;

	public abstract void onBound();
	
	public abstract SslInboundHandler getInboundHandler();
	
	public abstract SslOutboundHandler getOutboundHandler();

	public abstract void initialize();

	

}
