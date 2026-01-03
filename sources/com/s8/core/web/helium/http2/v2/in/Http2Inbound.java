package com.s8.core.web.helium.http2.v2.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v2.Http2Connection;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;
import com.s8.core.web.helium.http2.v2.Http2Settings;
import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;

public class Http2Inbound implements SslInboundHandler {

	final Http2Connection connection;
	
	final SslInbound sslInbound;
	
	/** direct cache of the other side of the connection (managed by connection) */
	public Http2Outbound outbound;
	
	
	private Receive reactFunc;
	
	private boolean isVerbose;


	
	public Http2Inbound(String name, Http2Connection connection, SslInbound sslInbound, boolean isVerbose) {
		super();
		this.connection = connection;
		this.sslInbound = sslInbound;
		this.isVerbose = isVerbose;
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
				int result = reactFunc.read(buffer);
				
				if((result & Receive.THROW_ERROR) != 0) {
					
				}
			}
		}
		catch(Throwable throwable) {
			if(isVerbose) {
				throwable.printStackTrace();	
			}
			connection.close();
		}
	}


	
	public boolean isVerbose() {
		return isVerbose;
	}
	
	public Http2Settings getEndpointSettings() {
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
