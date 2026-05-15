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

	
	/**
	 * 
	 * @return
	 */
	public abstract SslInboundHandler getSslInboundHandler();
	
	
	/**
	 * 
	 * @return
	 */
	public abstract SslOutboundHandler getSslOutboundHandler();

	
	public abstract void initialize();

	

}
