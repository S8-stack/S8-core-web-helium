package com.s8.core.web.helium.ssl;

import javax.net.ssl.SSLContext;

import com.s8.core.web.helium.HeEndpoint;

public interface SslEndpoint extends HeEndpoint {
	
	

	
	public SSLContext getSSLContext();

}
