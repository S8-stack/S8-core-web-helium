package com.s8.core.web.helium.rx;

/**
 * 
 */
public abstract class RxConnectionHandler {
	


	
	

	public final RxConnection rxConnection;
	
	
	public RxConnectionHandler(RxConnection rxConnection) {
		super();
		this.rxConnection = rxConnection;
	}
	

	public abstract void initialize();
	
	public abstract RxInboundHandler getRxInboundHandler();
	
	public abstract RxOutboundHandler getRxOutboundHandler();

	
	
}
