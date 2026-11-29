package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>DebugSslOutboundController</h1>
 * <p>
 * Base outbound handler for SSL tests: keeps a reference to the SSL outbound
 * and leaves only {@code onSending} to the test. Interruptions are reported to
 * the connection handler, not here.
 * </p>
 */
public abstract class DebugSslOutboundController implements HeOutboundHandler {

	
	public final HeOutbound outbound;
	
	/**
	 * @param outbound the SSL outbound of the connection
	 */
	public DebugSslOutboundController(HeOutbound outbound) {
		super();
		this.outbound = outbound;
	}


	/**
	 * No requirement: the SSL layer sizes its own buffers.
	 */
	@Override
	public int getRequiredInitialBufferCapacity() {
		return -1;
	}


	@Override
	public void onSent(int nBytesWritten) {
		/* nothing */
	}
	
}
