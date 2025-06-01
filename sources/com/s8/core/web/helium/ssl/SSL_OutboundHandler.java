package com.s8.core.web.helium.ssl;

public abstract class SSL_OutboundHandler {
	

	public SSL_Outbound sslOutbound;
	
	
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
	 * @param buffer
	 */
	public abstract void onSending();



}
