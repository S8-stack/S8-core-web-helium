package com.s8.core.web.helium.tests.rx;

import java.io.IOException;

import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.rx.RxInboundHandler;

public abstract class DebugRxInboundController implements RxInboundHandler {
	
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
	public int getRequiredInitialNetworkBufferCapacity() {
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
	
	
}
