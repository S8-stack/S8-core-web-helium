package com.s8.stack.arch.tests.web.rx;

import com.s8.core.web.helium.rx.RxConnectionController;
import com.s8.core.web.helium.rx.in.RxOutboundController;
import com.s8.core.web.helium.rx.out.RxInboundController;

public class RxConnectionHandler_Impl01 extends RxConnectionController {
	
	
	private RxInboundController inbound;
	
	private RxOutboundController outbound;

	
	public RxConnectionHandler_Impl01(RxInboundController inbound, RxOutboundController outbound) {
		super();
		this.inbound = inbound;
		this.outbound = outbound;
	}
	
	

	@Override
	public RxInboundController getRxInboundController() {
		return inbound;
	}

	@Override
	public RxOutboundController getRxOutboundController() {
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
