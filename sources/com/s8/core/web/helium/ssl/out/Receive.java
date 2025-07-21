package com.s8.core.web.helium.ssl.out;

public class Receive extends Step {

	public Receive(SslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		out.sslInbound.receive();
	}

}
