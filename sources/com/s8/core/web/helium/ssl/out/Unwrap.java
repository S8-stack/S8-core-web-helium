package com.s8.core.web.helium.ssl.out;

public class Unwrap extends Step {

	public Unwrap(StdSslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		out.sslInbound.ssl_launchUnwrap();	
	}

}
