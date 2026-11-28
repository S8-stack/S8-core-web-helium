package com.s8.core.web.helium.tests.ssl;

import java.io.IOException;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;


/**
 * 
 */
public abstract class DebugSslInboundController implements HeInboundHandler {

	public final HeInbound inbound;
	
	public DebugSslInboundController(HeInbound inbound) {
		super();
		this.inbound = inbound;
	}


	@Override
	public void onReinitializing() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public int getRequiredInitialBufferCapacity() {
		return -1;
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
