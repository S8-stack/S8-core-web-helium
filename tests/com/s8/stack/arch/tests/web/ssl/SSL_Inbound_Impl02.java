package com.s8.stack.arch.tests.web.ssl;

import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SSL_WebConfiguration;
import com.s8.core.web.helium.ssl.in.SslInbound;
import com.s8.core.web.helium.ssl.out.SslOutbound;

public abstract class SSL_Inbound_Impl02 extends SslInbound {

	public SSL_Inbound_Impl02(String name, SSL_WebConfiguration configuration) {
		super(name, configuration);
	}

	SslConnection connection;
	
	@Override
	public SslConnection getConnection() {
		return connection;
	}


	@Override
	public SslOutbound getOutbound() {
		return connection.getOutbound();
	}

}
