package com.s8.stack.arch.tests.web.ssl;

import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SSL_WebConfiguration;
import com.s8.core.web.helium.ssl.in.SslInbound;
import com.s8.core.web.helium.ssl.out.SslOutbound;

public abstract class SSL_Outbound_Impl02 extends SslOutbound {

	public SSL_Outbound_Impl02(String name, SSL_WebConfiguration configuration) {
		super(name, configuration);
	}

	SslConnection connection;
	
	@Override
	public SslConnection getConnection() {
		return connection;
	}
	
	@Override
	public SslInbound getInbound() {
		return connection.getInbound();
	}


}
