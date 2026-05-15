package com.s8.core.web.helium.tests.rx;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;


/**
 * 
 */
public class DebugRxConnectionController extends RxConnectionHandler {
	
	
	public final RxInboundHandler inboundController;
	
	public final RxOutboundHandler outboundController;
	
	/**
	 * 
	 * @param rxConnection
	 */
	public DebugRxConnectionController(RxConnection rxConnection,
			RxInboundHandler inboundController,
			RxOutboundHandler outboundController) {
		super(rxConnection);
		
		this.inboundController = inboundController;
		this.outboundController = outboundController;
	}

	

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}

	
	@Override
	public RxInboundHandler getRxInboundHandler() {
		return inboundController;
	}
	
	
	@Override
	public RxOutboundHandler getRxOutboundHandler() {
		return outboundController;
	}

}
