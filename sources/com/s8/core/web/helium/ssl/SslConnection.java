package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;


/**
 * 
 */
public abstract class SslConnection implements HeConnection, HeConnectionHandler {
	
	public final HeConnection rxConnection;
	
	public SslConnection(HeConnection connection) {
		super();
		this.rxConnection = connection;
	}


	@Override
	public void armTimeout(long delay) {
		rxConnection.armTimeout(delay);
	}


	@Override
	public void disarmTimeout() {
		rxConnection.disarmTimeout();
	}

}
