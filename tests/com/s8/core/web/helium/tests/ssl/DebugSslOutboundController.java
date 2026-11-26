package com.s8.core.web.helium.tests.ssl;

import java.io.IOException;

import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;

public abstract class DebugSslOutboundController extends HeOutboundHandler {

	public DebugSslOutboundController(HeOutbound outbound) {
		super(outbound);
	}

	
	

	@Override
	public int getRequiredInitialNetworkBufferCapacity() {
		return -1;
	}


	@Override
	public void onSent(int nBytesWritten) {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void onRemotelyClosed() {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void onFailed(IOException exception) {
		// TODO Auto-generated method stub
		
	}
	

	
}
