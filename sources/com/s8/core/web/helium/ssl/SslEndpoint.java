package com.s8.core.web.helium.ssl;

import javax.net.ssl.SSLContext;

import com.s8.core.web.helium.rx.RxEndpoint;

public interface SslEndpoint extends RxEndpoint {
	
	
	

	
	public SSLContext getSSLContext();

}
