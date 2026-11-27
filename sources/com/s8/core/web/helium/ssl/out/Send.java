package com.s8.core.web.helium.ssl.out;

public class Send extends Step {

	public Send(StdSslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		out.handledOutbound.send();
	}

}
