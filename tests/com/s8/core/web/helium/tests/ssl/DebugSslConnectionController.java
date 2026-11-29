package com.s8.core.web.helium.tests.ssl;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>DebugSslConnectionController</h1>
 * <p>
 * Test-side handler of an SSL connection, assembled from an inbound handler
 * and an outbound handler (see {@link DebugSslInboundController} and
 * {@link DebugSslOutboundController}). Lifecycle callbacks are no-ops except
 * {@link #onInterrupted(HeEvent)}, which logs the event: the SSL connection
 * has already closed itself when it is reported.
 * </p>
 */
public class DebugSslConnectionController implements HeConnectionHandler {
	
	
	public final HeConnection handledConnection;
	
	public final HeInboundHandler inbound;
	
	public final HeOutboundHandler outbound;
	

	/**
	 * @param connection the SSL connection
	 * @param inbound    handler of decrypted application bytes
	 * @param outbound   producer of application bytes to encrypt and send
	 */
	public DebugSslConnectionController(HeConnection connection, HeInboundHandler inbound, HeOutboundHandler outbound) {
		super();
		this.handledConnection = connection;
		this.inbound = inbound;
		this.outbound = outbound;
	}

	@Override
	public void onBound() {
		/* nothing */
	}

	@Override
	public HeInboundHandler getInboundHandler() {
		return inbound;
	}

	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outbound;
	}

	@Override
	public void initialize() {
		/* nothing */
	}

	/**
	 * The connection was interrupted and closed at SSL/Rx level: just log it.
	 */
	@Override
	public void onInterrupted(HeEvent event) {
		System.out.println("[DebugSslConnectionController] interrupted: " + event);
	}

}
