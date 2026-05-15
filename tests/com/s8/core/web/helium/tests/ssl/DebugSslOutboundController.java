package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.ssl.SslOutbound;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

public abstract class DebugSslOutboundController extends SslOutboundHandler {

	public DebugSslOutboundController(SslOutbound outbound) {
		super(outbound);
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
