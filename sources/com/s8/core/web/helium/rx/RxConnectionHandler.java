package com.s8.core.web.helium.rx;

public abstract class RxConnectionHandler {

	
	public abstract RxInboundHandler getInboundHandler();
	
	public abstract RxOutboundHandler getOutboundHandler();
	
	
}
