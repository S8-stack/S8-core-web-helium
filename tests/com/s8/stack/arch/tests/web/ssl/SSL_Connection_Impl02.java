package com.s8.stack.arch.tests.web.ssl;

import java.io.IOException;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

import javax.net.ssl.SSLEngine;

import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslEndpoint;
import com.s8.core.web.helium.ssl.in.SslInbound;
import com.s8.core.web.helium.ssl.out.SslOutbound;

public class SSL_Connection_Impl02 extends SslConnection {

	
	
	private SslEndpoint endpoint;
	private SslInbound inbound;
	
	
	private SslOutbound outbound;
	
	
	public SSL_Connection_Impl02(SSLEngine engine, boolean isServerSide, boolean isVerbose) throws IOException {
		super(engine, isServerSide, isVerbose);
		
		
	}


	@Override
	public SslInbound getInbound() {
		return inbound;
	}


	@Override
	public SslOutbound getOutbound() {
		return outbound;
	}


	@Override
	public SslEndpoint getEndpoint() {
		return endpoint;
	}


	@Override
	public void close() {
		ssl_close();
	}

}
