package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.ssl.in.SslInboundController;


/**
 * 
 */
public abstract class DebugSslInboundController implements SslInboundController {

	
	public final SslInbound inbound;
	
	public DebugSslInboundController(SslInbound inbound) {
		super();
		this.inbound = inbound;
	}

	@Override
	public SslInbound getSslInbound() {
		return inbound;
	}

	@Override
	public void onReinitializing() {
		// TODO Auto-generated method stub
		
	}

}
