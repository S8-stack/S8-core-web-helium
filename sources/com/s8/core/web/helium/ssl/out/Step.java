package com.s8.core.web.helium.ssl.out;


/**
 * 
 */
abstract class Step {

	public final StdSslOutbound out;
	
	public Step(StdSslOutbound outbound) {
		super();
		this.out = outbound;
	}
	
	public abstract void take();
	
	
}
