package com.s8.core.web.helium.ssl.out;

public class Send extends Step {

	public Send(SslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		out.rxOutbound.send();
	}

}
