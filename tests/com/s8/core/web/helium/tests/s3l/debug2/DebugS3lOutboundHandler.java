package com.s8.core.web.helium.tests.s3l.debug2;

import java.io.IOException;

import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>DebugS3lOutboundHandler</h1>
 * <p>
 * Base outbound handler for S3L tests: keeps a reference to the S3L outbound
 * and provides no-op defaults for every callback but {@code onSending}, which
 * the test implements. Replaces the former {@code SslOutboundHandler}
 * dependency, which no longer exists.
 * </p>
 */
public abstract class DebugS3lOutboundHandler implements HeOutboundHandler {


	public final HeOutbound outbound;


	/**
	 * @param outbound the S3L outbound of the connection
	 */
	public DebugS3lOutboundHandler(HeOutbound outbound) {
		super();
		this.outbound = outbound;
	}


	/**
	 * No requirement: the S3L layer sizes its own buffers.
	 */
	@Override
	public int getRequiredInitialBufferCapacity() {
		return -1;
	}

	@Override
	public void onSent(int nBytesWritten) {
	}

	@Override
	public void onRemotelyClosed() {
	}

	@Override
	public void onFailed(IOException exception) {
		System.err.println("[DebugS3lOutboundHandler] sending failed: " + exception.getMessage());
	}
}
