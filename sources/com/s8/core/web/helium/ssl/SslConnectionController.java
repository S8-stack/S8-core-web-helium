package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.ssl.in.SslInboundController;
import com.s8.core.web.helium.ssl.out.SslOutboundController;

/**
 *
 * 
 * 
 * @author pc
 */
public abstract class SslConnectionController {


	public SslConnection sslConnection;

	public abstract void onBound();
	
	public abstract SslInboundController getSslInboundController();
	
	public abstract SslOutboundController getSslOutboundController();

	public abstract void initialize();

	

}
