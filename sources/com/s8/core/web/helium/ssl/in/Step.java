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
	
	



	void thenWrap() {
		in.steps.add(new Wrap(in));
	}
	
	
	void thenUnwrap() {
		in.steps.add(new Unwrap(in));	
	}
	


	void thenReceive() {
		in.steps.add(new Receive(in));
	}
	


	void thenRunDelegated() {
		in.steps.add(new RunDelegated(in));
	}
	
	
	void thenClose() {
		in.steps.add(new Close(in));
	}
	
}
