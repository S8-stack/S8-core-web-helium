package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;

public class DebugSslConnectionController implements HeConnectionHandler {
	
	
	public final HeConnection handledConnection;
	
	public final HeInboundHandler inbound;
	
	public final HeOutboundHandler outbound;
	
	
	

	public DebugSslConnectionController(HeConnection connection, HeInboundHandler inbound, HeOutboundHandler outbound) {
		super();
		this.handledConnection = connection;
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
