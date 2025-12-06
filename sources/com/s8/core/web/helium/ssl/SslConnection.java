package com.s8.core.web.helium.ssl;

public interface SslConnection {
	
	

	public SslInbound getInbound();
	
	
	public SslOutbound getOutbound();


	public void resume();


	public void ssl_close();

}
