package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.v1.hpack.HPACK_Context;
import com.s8.core.web.helium.ssl.SslClient;

public abstract class HTTP2_Client extends SslClient implements HTTP2_Endpoint {
	
	/**
	 * HPACK context
	 */
	private HPACK_Context HPACK_context;
	

	public HTTP2_Client(HeWebConfiguration configuration) throws Exception {
		super(configuration);
		
		// initialize
		HPACK_context = new HPACK_Context(configuration.http2Layer.isHPACKVerbose);
	}
	

	@Override
	public void start() throws Exception {
		startHTTP2();
		startSSL();
		startRxLayer();
	}
	
	public void startHTTP2() throws Exception {
		
		
	}

	
	@Override
	public HPACK_Context HPACK_getContext() {
		return HPACK_context;
	}
	
	

}
