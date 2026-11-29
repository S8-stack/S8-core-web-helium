package com.s8.core.web.helium.http2.std;

import com.s8.core.web.helium.http2.std.in.request.Http2Request;

public abstract class StdHttp2ConnectionController {

	public StdHttp2Connection connection;

	public abstract void onBound();
	
	
	public abstract void initialize();
	
	
	/**
	 * <p>
	 * This method MUST NOT be made thread-safe since encapsulated into thread-safe
	 * code at <code>RxConnection</code> level, thanks to Rx pull/pushOps internal
	 * blocks (where <code>HTTP2_onMessageReceived</code> is called) methods are
	 * thread-safe thanks to CAS
	 * </p>
	 * 
	 * @param frame
	 */
	public abstract void onMessageReceived(Http2Request request);
	
	
	public abstract void onRemotelyClosed();

	public abstract void onFailed(Exception exception);
}
