package com.s8.core.web.helium.ssl.in;

import java.nio.ByteBuffer;

/**
 * Inbound part of the SSL_Endpoint
 * 
 * @author pc
 *
 */
public abstract class SslInboundController {


	public SslInbound inbound;


	
	public abstract void onBound();
	
	protected abstract void initialize();

	
	
	/**
	 * 
	 */
	public abstract void onReinitializing();

	
	public abstract void onReceived(ByteBuffer buffer);


	
}
