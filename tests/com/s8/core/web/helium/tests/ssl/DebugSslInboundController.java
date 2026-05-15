package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;


/**
 * 
 */
public abstract class DebugSslInboundController extends SslInboundHandler {

	
	
	public DebugSslInboundController(SslInbound inbound) {
		super(inbound);
	}


	@Override
	public void onReinitializing() {
		// TODO Auto-generated method stub
		
	}

}
