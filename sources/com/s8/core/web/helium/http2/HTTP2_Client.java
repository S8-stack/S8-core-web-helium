package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.ssl.SslClient;

public abstract class HTTP2_Client extends SslClient implements HTTP2_Endpoint {
	
	

	public HTTP2_Client(HeWebConfiguration configuration) throws Exception {
		super(configuration);
		
	}
	

	@Override
	public void start() throws Exception {
		startHTTP2();
		startSSL();
		startRxLayer();
	}
	
	public void startHTTP2() throws Exception {
		
		
	}

	

}
