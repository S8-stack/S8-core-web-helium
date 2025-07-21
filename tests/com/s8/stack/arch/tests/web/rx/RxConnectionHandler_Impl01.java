package com.s8.stack.arch.tests.web.rx;

import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;

public class RxConnectionHandler_Impl01 extends RxConnectionHandler {
	
	
	private RxInboundHandler inbound;
	
	private RxOutboundHandler outbound;

	
	public RxConnectionHandler_Impl01(RxInboundHandler inbound, RxOutboundHandler outbound) {
		super();
		this.inbound = inbound;
		this.outbound = outbound;
	}
	
	

	@Override
	public RxInboundHandler getInboundHandler() {
		return inbound;
	}

	@Override
	public RxOutboundHandler getOutboundHandler() {
		return outbound;
	}



	@Override
	public void onBound() {
		// TODO Auto-generated method stub
		
	}



	@Override
	protected void initialize() {
		// TODO Auto-generated method stub
		
	}


}
