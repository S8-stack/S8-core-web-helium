package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.ssl.SslConnection;

public class DebugSslConnectionController extends HeConnectionHandler {
	
	
	
	public final HeInboundHandler inbound;
	
	public final HeOutboundHandler outbound;
	
	
	

	public DebugSslConnectionController(SslConnection connection, HeInboundHandler inbound, HeOutboundHandler outbound) {
		super(connection);
		this.inbound = inbound;
		this.outbound = outbound;
	}

	@Override
	public void onBound() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public HeInboundHandler getInboundHandler() {
		return inbound;
	}

	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outbound;
	}

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}

}
