package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.ssl.in.SslInboundController;
import com.s8.core.web.helium.ssl.out.SslOutboundController;

/**
 *
 * 
 * 
 * @author pc
 */
public interface SslConnectionController {


	

	public abstract void onBound();

	public SslConnection getSslConnection();
	
	public abstract SslInboundController getSslInboundController();
	
	public abstract SslOutboundController getSslOutboundController();

	public abstract void initialize();

	

}
