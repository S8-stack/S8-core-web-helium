package com.s8.core.web.helium.s3l;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;

/**
 * 
 */
public abstract class S3lConnection implements HeConnection, HeConnectionHandler {
	
	
	
	public final HeConnection handledConnection;
	


	public S3lConnection(HeConnection connection) {
		super();
		this.handledConnection = connection;
	}


	@Override
	public void armTimeout(long delay) {
		handledConnection.armTimeout(delay);
	}


	@Override
	public void disarmTimeout() {
		handledConnection.disarmTimeout();
	}

}
