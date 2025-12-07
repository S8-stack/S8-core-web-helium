package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

public class DebugSslConnectionController implements SslConnectionHandler {
	
	
	public final SslConnection connection;
	
	public final SslInboundHandler inbound;
	
	public final SslOutboundHandler outbound;
	
	
	

	public DebugSslConnectionController(SslConnection connection, SslInboundHandler inbound, SslOutboundHandler outbound) {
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
	public SslInboundHandler getSslInboundHandler() {
		return inbound;
	}

	@Override
	public SslOutboundHandler getSslOutboundHandler() {
		return outbound;
	}

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}

}
