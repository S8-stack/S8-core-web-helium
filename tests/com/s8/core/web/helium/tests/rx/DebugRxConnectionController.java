package com.s8.core.web.helium.tests.rx;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>DebugRxConnectionController</h1>
 * <p>
 * Test-side handler of a raw Rx connection, assembled from an inbound handler
 * and an outbound handler (see {@link DebugRxInboundController} and
 * {@link DebugRxOutboundController}). Lifecycle callbacks are no-ops except
 * {@link #onInterrupted(HeEvent)}, which logs the event: the Rx connection has
 * already closed itself when it is reported.
 * </p>
 */
public class DebugRxConnectionController implements HeConnectionHandler {
	
	public HeConnection handledConnection;
	
	public final HeInboundHandler inboundController;
	
	public final HeOutboundHandler outboundController;
	
	/**
	 * @param connection         the Rx connection
	 * @param inboundController  handler of received network bytes
	 * @param outboundController producer of network bytes to send
	 */
	public DebugRxConnectionController(HeConnection connection,
			HeInboundHandler inboundController,
			HeOutboundHandler outboundController) {
		super();
		
		this.handledConnection = connection;
		
		this.inboundController = inboundController;
		this.outboundController = outboundController;
	}

	
	@Override
	public void initialize() {
		/* nothing */
	}

	
	@Override
	public HeInboundHandler getInboundHandler() {
		return inboundController;
	}
	
	
	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outboundController;
	}


	@Override
	public void onBound() {
		/* nothing */
	}


	/**
	 * The connection was interrupted and closed at Rx level: just log it.
	 */
	@Override
	public void onInterrupted(HeEvent event) {
		System.out.println("[DebugRxConnectionController] interrupted: " + event);
	}

}
