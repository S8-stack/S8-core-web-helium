package com.s8.core.web.helium.ssl.out;

class RunDelegated extends Step {

	public RunDelegated(SslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		out.runDelegatedTasks();
	}

	
}
