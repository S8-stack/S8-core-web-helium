package com.s8.core.web.helium.tests.rx;

import java.io.IOException;

import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.rx.RxOutboundHandler;

public abstract class DebugRxOutboundController extends RxOutboundHandler {
	
	
	
	
	public DebugRxOutboundController(RxOutbound outbound) {
		super(outbound);
	}


	@Override
	public int getRequiredInitialNetworkBufferCapacity() {
		return RxOutbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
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
