package com.s8.core.web.helium.ssl.out;

import java.nio.ByteBuffer;

public abstract class SslOutboundController {
	

	public SslOutbound sslOutbound;
	
	
	protected abstract void onBound();
	

	protected abstract void initialize();
	
	
	
	/**
	 * handshaking has been successfully completed, connection is now ready
	 */
	public abstract void onHandshakingCompleted();
	
	
	/**
	 * 
	 */
	public abstract void onReinitializing();
	

	
	/**
	 * 
	 * @param buffer the application buffer
	 */
	public abstract void onSending(ByteBuffer buffer);



}
