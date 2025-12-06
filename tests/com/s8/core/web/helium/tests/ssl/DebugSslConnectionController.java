package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionController;
import com.s8.core.web.helium.ssl.in.SslInboundController;
import com.s8.core.web.helium.ssl.out.SslOutboundController;

public class DebugSslConnectionController implements SslConnectionController {
	
	
	public final SslConnection connection;
	
	public final SslInboundController inbound;
	
	public final SslOutboundController outbound;
	
	
	

	public DebugSslConnectionController(SslConnection connection, SslInboundController inbound, SslOutboundController outbound) {
		super();
		this.connection = connection;
		this.inbound = inbound;
		this.outbound = outbound;
	}

	@Override
	public void onBound() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public SslConnection getSslConnection() {
		return connection;
	}

	@Override
	public SslInboundController getSslInboundController() {
		return inbound;
	}

	@Override
	public SslOutboundController getSslOutboundController() {
		return outbound;
	}

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}

}
