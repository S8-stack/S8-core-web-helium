package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;


/**
 * 
 */
public abstract class SslConnection extends HeConnectionHandler implements HeConnection  {
	
	
	public SslConnection(HeConnection connection) {
		super(connection);
	}
	
}
