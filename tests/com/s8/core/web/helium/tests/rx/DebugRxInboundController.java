package com.s8.core.web.helium.tests.rx;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.rx.RxInbound;

public abstract class DebugRxInboundController implements HeInboundHandler {
	
	public final HeInbound inbound;
	
	public DebugRxInboundController(HeInbound inbound) {
		super();
		this.inbound = inbound;
	}

	

	@Override
	public int getRequiredInitialBufferCapacity() {
		return RxInbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}	


	@Override
	public void onRemotelyClosed() throws IOException {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		// TODO Auto-generated method stub
		
	}
	
	@Override
	public void onReinitializing() {
		// TODO Auto-generated method stub
		
	}
	

	/**
	 * read bytes from network buffer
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
