package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;


/**
 * <h1>DebugSslInboundController</h1>
 * <p>
 * Base inbound handler for SSL tests: keeps a reference to the SSL inbound and
 * leaves only {@code onReceived} to the test. Interruptions are reported to
 * the connection handler, not here.
 * </p>
 */
public abstract class DebugSslInboundController implements HeInboundHandler {

	public final HeInbound inbound;
	
	/**
	 * @param inbound the SSL inbound of the connection
	 */
	public DebugSslInboundController(HeInbound inbound) {
		super();
		this.inbound = inbound;
	}


	@Override
	public void onReinitializing() {
		/* nothing */
	}

	/**
	 * No requirement: the SSL layer sizes its own buffers.
	 */
	@Override
	public int getRequiredInitialBufferCapacity() {
		return -1;
	}
}
