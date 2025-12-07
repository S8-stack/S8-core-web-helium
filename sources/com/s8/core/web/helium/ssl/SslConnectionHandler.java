package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

/**
 *
 * 
 * 
 * @author pc
 */
public interface SslConnectionHandler {


	

	public abstract void onBound();

	public SslConnection getSslConnection();
	
	public abstract SslInboundHandler getSslInboundHandler();
	
	public abstract SslOutboundHandler getSslOutboundHandler();

	public abstract void initialize();

	

}
