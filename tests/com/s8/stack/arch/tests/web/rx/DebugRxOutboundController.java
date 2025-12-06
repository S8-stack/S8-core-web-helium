package com.s8.stack.arch.tests.web.rx;

import java.io.IOException;

import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.rx.RxOutboundController;

public abstract class DebugRxOutboundController implements RxOutboundController {
	
	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = 16834;
	

	public final RxOutbound outbound;
	
	
	
	public DebugRxOutboundController(RxOutbound outbound) {
		super();
		this.outbound = outbound;
	}

	@Override
	public RxOutbound getOutbound() {
		return outbound;
	}

	@Override
	public int getInitialBufferCapacity() {
		return DEFAULT_INITIAL_BUFFER_CAPACITY;
	}
	
	@Override
	public void onRemotelyClosed() {
		// TODO Auto-generated method stub

	}


	@Override
	public void onPostSending(int nBytesWritten) throws IOException {
		// TODO Auto-generated method stub

	}

	@Override
	public void onFailed(IOException exception) {
		// TODO Auto-generated method stub

	}



}
