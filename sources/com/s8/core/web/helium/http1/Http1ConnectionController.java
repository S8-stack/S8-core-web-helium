package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.http1.messages.HTTP1_Request;

/**
 * 
 * @author pierreconvert
 *
 */
public abstract class Http1ConnectionController {
	
	public Http1Connection connection;

	public abstract void initialize();

	public abstract void onReceivedRequest(HTTP1_Request request);
}
