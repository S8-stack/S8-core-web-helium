package com.s8.core.web.helium.ssl.in;


/**
 * 
 */
abstract class Step {

	public final SslInbound in;
	
	public Step(SslInbound inbound) {
		super();
		this.in = inbound;
	}
	
	public abstract void take();
	
	


	
}
