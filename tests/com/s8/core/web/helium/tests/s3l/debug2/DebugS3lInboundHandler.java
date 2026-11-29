package com.s8.core.web.helium.tests.s3l.debug2;

import java.io.IOException;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;


/**
 * <h1>DebugS3lInboundHandler</h1>
 * <p>
 * Base inbound handler for S3L tests: keeps a reference to the S3L inbound and
 * provides no-op defaults for every callback but {@code onReceived}, which the
 * test implements. Replaces the former {@code SslInboundHandler} dependency,
 * which no longer exists.
 * </p>
 */
public abstract class DebugS3lInboundHandler implements HeInboundHandler {


	public final HeInbound inbound;


	/**
	 * @param inbound the S3L inbound of the connection
	 */
	public DebugS3lInboundHandler(HeInbound inbound) {
		super();
		this.inbound = inbound;
	}


	@Override
	public void onReinitializing() {
	}

	/**
	 * No requirement: the S3L layer sizes its own buffers.
	 */
	@Override
	public int getRequiredInitialBufferCapacity() {
		return -1;
	}

	@Override
	public void onRemotelyClosed() throws IOException {
		System.out.println("[DebugS3lInboundHandler] remotely closed");
	}

	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		System.err.println("[DebugS3lInboundHandler] reception failed: " + exception.getMessage());
	}
}
