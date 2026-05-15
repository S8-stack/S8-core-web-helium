package com.s8.core.web.helium.ssl.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.ssl.SslInbound;

/**
 * Inbound part of the SSL_Endpoint
 * 
 * @author pc
 *
 */
public abstract class SslInboundHandler {

	
	public final SslInbound sslInbound;
	
	
	public SslInboundHandler(SslInbound sslInbound) {
		super();
		this.sslInbound = sslInbound;
	}


	/**
	 * 
	 */
	public abstract void onReinitializing();

	
	/**
	 * 
	 * @param buffer
	 */
	public abstract void onReceived(ByteBuffer buffer);


	
}
