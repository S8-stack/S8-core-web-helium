package com.s8.core.web.helium.http2.v1.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v1.Http2Connection;
import com.s8.core.web.helium.http2.v1.out.Http2Outbound;
import com.s8.core.web.helium.http2.v1.settings.Http2SettingsV1;
import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;

public class Http2Inbound implements SslInboundHandler {

	final Http2Connection connection;
	
	final SslInbound sslInbound;
	
	/** direct cache of the other side of the connection (managed by connection) */
	public Http2Outbound outbound;
	
	
	private ReactiveFunction reactFunc;
	
	private boolean HTTP2_isVerbose;


	
	public Http2Inbound(String name, Http2Connection connection, SslInbound sslInbound, boolean isVerbose) {
		super();
		this.connection = connection;
		this.sslInbound = sslInbound;
		this.HTTP2_isVerbose = isVerbose;
	}
	
	
	
	
	/**
	 * 
	 * @param connection
	 */
	/*
	public void bind(HTTP2_Connection connection) {

		// Rx
		rxBind(connection);
		
		// SSL
		//ssl_bind(connection);
		
		// HTTP2
		HTTP2_bind(connection);
	}
	*/


	
	public void initialize() {
		if(connection.isServerSide()) {
			reactFunc = new ReceivePreface(this);
		}
	}
	


	@Override
	public void onReinitializing() {
		initialize();
	}

	
	@Override
	public void onReceived(ByteBuffer buffer) {
		try {
			while(reactFunc!=null && buffer.hasRemaining()) {
				reactFunc = reactFunc.apply(buffer);
			}
		}
		catch(Throwable throwable) {
			if(HTTP2_isVerbose) {
				throwable.printStackTrace();	
			}
			connection.close();
		}
	}


	
	public boolean isVerbose() {
		return HTTP2_isVerbose;
	}
	
	public Http2SettingsV1 getEndpointSettings() {
		return connection.settings;
	}

	public Http2Connection getEndpoint() {
		return connection;
	}

	public void close() {
		connection.close();
	}




	@Override
	public SslInbound getSslInbound() {
		return sslInbound;
	}




}
