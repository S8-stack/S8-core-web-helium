package com.s8.core.web.helium;

/**
 * 
 */
public abstract class HeConnectionHandler {
	


	
	

	public final HeConnection handledConnection;
	
	
	public HeConnectionHandler(HeConnection connection) {
		super();
		this.handledConnection = connection;
	}
	

	public abstract void initialize();
	
	public abstract HeInboundHandler getInboundHandler();
	
	public abstract HeOutboundHandler getOutboundHandler();


	/**
	 * 
	 */
	public abstract void onBound();

	
	
}
