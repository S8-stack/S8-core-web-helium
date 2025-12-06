package com.s8.core.web.helium.ssl.out;

public class Receive extends Step {

	public Receive(StdSslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		out.sslInbound.receive();
	}

}
