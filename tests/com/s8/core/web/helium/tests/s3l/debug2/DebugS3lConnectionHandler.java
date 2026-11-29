package com.s8.core.web.helium.tests.s3l.debug2;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>DebugS3lConnectionHandler</h1>
 * <p>
 * Test-side connection handler of an S3L connection assembled from an inbound
 * handler and an outbound handler (see {@link DebugS3lInboundHandler} and
 * {@link DebugS3lOutboundHandler}). Mirrors the SSL test helper
 * {@code DebugSslConnectionController}: the S3L connection is a plain
 * {@link HeConnection} for the layer above. Lifecycle callbacks are no-ops
 * except {@link #onInterrupted(HeEvent)}, which logs the event: the S3L
 * connection has already closed itself when it is reported.
 * </p>
 */
public class DebugS3lConnectionHandler implements HeConnectionHandler {


	public final HeConnection connection;

	public final HeInboundHandler inbound;

	public final HeOutboundHandler outbound;


	/**
	 * @param connection the S3L connection
	 * @param inbound    handler of delivered application bytes
	 * @param outbound   producer of application bytes to send
	 */
	public DebugS3lConnectionHandler(HeConnection connection, HeInboundHandler inbound, HeOutboundHandler outbound) {
		super();
		this.connection = connection;
		this.inbound = inbound;
		this.outbound = outbound;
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
	public void onBound() {
	}

	@Override
	public void initialize() {
	}

	/**
	 * The connection was interrupted and closed at S3L/Rx level: just log it.
	 */
	@Override
	public void onInterrupted(HeEvent event) {
		System.out.println("[DebugS3lConnectionHandler] interrupted: " + event);
	}
}
