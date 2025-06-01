package com.s8.core.web.helium.rx;

public abstract class RxConnectionHandler {
	

	public RxConnection rxConnection;

	public abstract void onBound();
	
	public abstract RxInboundHandler getInboundHandler();
	
	public abstract RxOutboundHandler getOutboundHandler();

	
	protected abstract void initialize();
	
}
