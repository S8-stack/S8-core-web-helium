package com.s8.core.web.helium.tests.ssl;

import java.io.IOException;

import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;

public abstract class DebugSslOutboundController implements HeOutboundHandler {

	
	public final HeOutbound outbound;
	
	public DebugSslOutboundController(HeOutbound outbound) {
		super();
		this.outbound = outbound;
	}

	
	

	@Override
	public int getRequiredInitialBufferCapacity() {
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
