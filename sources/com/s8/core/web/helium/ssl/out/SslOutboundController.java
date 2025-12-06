package com.s8.core.web.helium.ssl.out;

import java.nio.ByteBuffer;

public interface SslOutboundController {
	
	
	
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
