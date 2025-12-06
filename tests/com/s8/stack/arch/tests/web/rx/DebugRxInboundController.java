package com.s8.stack.arch.tests.web.rx;

import java.io.IOException;

import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.rx.RxInboundController;

public abstract class DebugRxInboundController implements RxInboundController {

	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = 16834;
	
	public final RxInbound inbound;
	
	
	public DebugRxInboundController(RxInbound inbound) {
		super();
		this.inbound = inbound;
	}

	@Override
	public RxInbound getInbound() {
		return inbound;
	}
	

	@Override
	public int getInitialBufferCapacity() {
		return DEFAULT_INITIAL_BUFFER_CAPACITY;
	}	


	@Override
	public void onRemotelyClosed() throws IOException {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		// TODO Auto-generated method stub
		
	}
	
	
}
