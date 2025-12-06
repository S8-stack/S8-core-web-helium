package com.s8.core.web.helium.ssl.in;


/**
 * 
 */
abstract class Step {

	public final StdSslInbound in;
	
	public Step(StdSslInbound inbound) {
		super();
		this.in = inbound;
	}
	
	public abstract void take();
	
	


	
}
