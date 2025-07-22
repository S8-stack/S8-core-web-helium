package com.s8.core.web.helium.ssl.out;


/**
 * 
 */
abstract class Step {

	public final SslOutbound out;
	
	public Step(SslOutbound outbound) {
		super();
		this.out = outbound;
	}
	
	public abstract void take();
	
	
}
