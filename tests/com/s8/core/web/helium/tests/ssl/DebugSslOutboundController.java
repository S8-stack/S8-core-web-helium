package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.ssl.SslOutbound;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

public abstract class DebugSslOutboundController implements SslOutboundHandler {

	public final SslOutbound outbound;

	public DebugSslOutboundController(SslOutbound outbound) {
		super();
		this.outbound = outbound;
	}

	
	@Override
	public void onHandshakingCompleted() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void onReinitializing() {
		// TODO Auto-generated method stub
		
	}

	
}
