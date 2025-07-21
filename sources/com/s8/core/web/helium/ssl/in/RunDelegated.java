package com.s8.core.web.helium.ssl.in;

public class RunDelegated extends Step {

	public RunDelegated(SslInbound inbound) {
		super(inbound);
	}

	@Override
	public void take() {

		/**
		 * Synchronous to make code easier (stability > performance)
		 */

		Runnable runnable;
		while ((runnable = in.engine.getDelegatedTask()) != null) {
			runnable.run();
		}
	}

}
