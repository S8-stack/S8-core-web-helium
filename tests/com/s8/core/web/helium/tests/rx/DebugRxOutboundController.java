package com.s8.core.web.helium.tests.rx;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.rx.RxOutbound;


/**
 * <h1>DebugRxOutboundController</h1>
 * <p>
 * Base outbound handler for raw Rx tests: keeps a reference to the Rx outbound
 * (to write its network buffer) and leaves only {@code onSending} to the test.
 * Interruptions are reported to the connection handler, not here.
 * </p>
 */
public abstract class DebugRxOutboundController implements HeOutboundHandler {
	
	
	public final HeOutbound outbound;
	
	/**
	 * @param outbound the Rx outbound of the connection
	 */
	public DebugRxOutboundController(HeOutbound outbound) {
		super();
		this.outbound = outbound;
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		return RxOutbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}
	

	@Override
	public void onSent(int nBytesWritten) {
		/* nothing */
	}


	/**
	 * Write as many of the given bytes as fit in the network buffer.
	 *
	 * @param bytes the bytes to write
	 */
	public void writeNetworkBuffer(byte[] bytes) {
		ByteBuffer networkBuffer = outbound.getBuffer();
		int n = Math.min(networkBuffer.remaining(), bytes.length);
		networkBuffer.put(bytes, 0, n);
	}


}
