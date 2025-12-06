package com.s8.core.web.helium.rx;

/**
 * 
 */
public interface RxConnectionController {
	


	
	public abstract void initialize();
	

	public RxConnection getRxConnection();
	
	public RxInboundController getRxInboundController();
	
	public RxOutboundController getRxOutboundController();

	
	
}
