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
	
	

	void thenWrap() {
		out.steps.add(new Wrap(out));
	}
	
	
	void thenUnwrap() {
		out.steps.add(new Unwrap(out));	
	}
	

	void thenSend() {
		out.steps.add(new Send(out));	
	}
	

	void thenReceive() {
		out.steps.add(new Receive(out));
	}
	


	void thenRunDelegated() {
		out.steps.add(new RunDelegated(out));
	}
	
	
	void thenClose() {
		out.steps.add(new Close(out));
	}
	
}
