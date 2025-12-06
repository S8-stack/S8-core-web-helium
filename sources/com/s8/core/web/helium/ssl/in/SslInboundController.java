package com.s8.core.web.helium.ssl.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.ssl.SslInbound;

/**
 * Inbound part of the SSL_Endpoint
 * 
 * @author pc
 *
 */
public interface SslInboundController {


	public SslInbound getSslInbound();



	
	
	/**
	 * 
	 */
	public abstract void onReinitializing();

	
	public abstract void onReceived(ByteBuffer buffer);


	
}
