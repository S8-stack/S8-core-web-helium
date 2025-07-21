package com.s8.core.web.helium.ssl.in;

public class Wrap extends Step {

	public Wrap(SslInbound inbound) {
		super(inbound);
	}

	@Override
	public void take() {
		in.sslOutbound.ssl_launchWrap();
	}

}
