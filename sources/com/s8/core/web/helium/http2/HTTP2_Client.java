package com.s8.core.web.helium.http2;

import com.s8.core.arch.silicon.Event;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeWebConfiguration;

public class HTTP2_Client implements HTTP2_Endpoint, HeClient {
	
	
	private final HeClient sslClient;
	
	protected HeEndpointHandler handler;
	

	public HTTP2_Client(HeClient sslClient, HeWebConfiguration configuration) throws Exception {
		super();
		this.sslClient = sslClient;
		sslClient.bindHandler(connection -> {
			//return null;
			throw new RuntimeException("Not implemented yet");
		});
	}
	
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}
	

	@Override
	public void start() throws Exception {
		startHTTP2();
		sslClient.start();
	}
	
	public void startHTTP2() throws Exception {
		
		
	}


	@Override
	public void stop(Event stopping) throws Exception {
		sslClient.stop(stopping);
	}


	@Override
	public void send() {
		sslClient.send();
	}


	@Override
	public void receive() {
		sslClient.receive();
	}

	@Override
	public String getName() {
		return sslClient.getName();
	}

	

}
