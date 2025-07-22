package com.s8.core.web.helium.http2;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.settings.HTTP2_Settings;
import com.s8.core.web.helium.http2.utilities.ReceivingPreface;
import com.s8.core.web.helium.ssl.in.SslInboundController;

public class Http2Inbound extends SslInboundController {

	private final Http2Connection connection;
	
	/** direct cache of the othe side of the connection (managed by connection) */
	Http2Outbound outbound;
	
	
	private HTTP2_IOReactive state;
	
	private boolean HTTP2_isVerbose;


	
	public Http2Inbound(String name, Http2Connection connection, Http2Configuration configuration) {
		super();
		this.connection = connection;
		this.HTTP2_isVerbose = configuration.isHTTP2Verbose;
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



	@Override
	public void onBound() {
		// TODO Auto-generated method stub
		
	}




	
	public void initialize() {
		if(connection.isServerSide()) {
			state = new ReceivingPreface(this);
		}
	}
	

	public void setState(HTTP2_IOReactive state) {
		this.state = state;
	}


	@Override
	public void onReinitializing() {
		initialize();
	}

	
	@Override
	public void onReceived(ByteBuffer buffer) {
		try {
			while(state!=null && buffer.hasRemaining()) {
				HTTP2_Error error = state.on(buffer);
				if(error!=HTTP2_Error.NO_ERROR) {
					connection.close();
				}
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
	
	public HTTP2_Settings getEndpointSettings() {
		return connection.settings;
	}

	public Http2Connection getEndpoint() {
		return connection;
	}

	public void close() {
		connection.close();
	}




}
