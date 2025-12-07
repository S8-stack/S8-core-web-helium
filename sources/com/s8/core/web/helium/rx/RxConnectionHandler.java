package com.s8.core.web.helium.rx;

/**
 * 
 */
public interface RxConnectionHandler {
	


	
	public abstract void initialize();
	

	public RxConnection getRxConnection();
	
	public RxInboundHandler getRxInboundHandler();
	
	public RxOutboundHandler getRxOutboundHandler();

	
	
}
