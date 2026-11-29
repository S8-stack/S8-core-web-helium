package com.s8.core.web.helium.tests.rx;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.rx.RxInbound;


/**
 * <h1>DebugRxInboundController</h1>
 * <p>
 * Base inbound handler for raw Rx tests: keeps a reference to the Rx inbound
 * (to re-arm reception and read its network buffer) and leaves only
 * {@code onReceived} to the test. Interruptions are reported to the connection
 * handler, not here.
 * </p>
 */
public abstract class DebugRxInboundController implements HeInboundHandler {
	
	public final HeInbound inbound;
	
	/**
	 * @param inbound the Rx inbound of the connection
	 */
	public DebugRxInboundController(HeInbound inbound) {
		super();
		this.inbound = inbound;
	}

	
	@Override
	public int getRequiredInitialBufferCapacity() {
		return RxInbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}	

	
	@Override
	public void onReinitializing() {
		/* nothing */
	}
	

	/**
	 * Read all remaining bytes of the network buffer.
	 *
	 * @return the bytes read
	 */
	public byte[] readNetworkBuffer() {
		ByteBuffer buffer = inbound.getBuffer();
		byte[] bytes = null;
		int length = buffer.remaining();
		bytes = new byte[length];
		buffer.get(bytes);

		return bytes;
	}
}
