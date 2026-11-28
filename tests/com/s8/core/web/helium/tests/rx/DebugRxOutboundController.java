package com.s8.core.web.helium.tests.rx;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.rx.RxOutbound;

public abstract class DebugRxOutboundController implements HeOutboundHandler {
	
	
	public final HeOutbound outbound;
	
	public DebugRxOutboundController(HeOutbound outbound) {
		super();
		this.outbound = outbound;
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		return RxOutbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}
	
	@Override
	public void onRemotelyClosed() {
		// TODO Auto-generated method stub

	}


	@Override
	public void onSent(int nBytesWritten) {
		// TODO Auto-generated method stub

	}

	@Override
	public void onFailed(IOException exception) {
		// TODO Auto-generated method stub

	}


	public void writeNetworkBuffer(byte[] bytes) {
		ByteBuffer networkBuffer = outbound.getBuffer();
		int n = Math.min(networkBuffer.remaining(), bytes.length);
		networkBuffer.put(bytes, 0, n);
	}


}
