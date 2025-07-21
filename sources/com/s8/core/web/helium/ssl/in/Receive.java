package com.s8.core.web.helium.ssl.in;

public class Receive extends Step {

	public Receive(SslInbound inbound) {
		super(inbound);
	}

	@Override
	public void take() {
		in.rxInbound.receive();
	}

}
