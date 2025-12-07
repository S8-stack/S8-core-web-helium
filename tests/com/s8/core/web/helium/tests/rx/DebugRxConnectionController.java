package com.s8.core.web.helium.tests.rx;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;


/**
 * 
 */
public class DebugRxConnectionController implements RxConnectionHandler {
	
	public final RxConnection connection;
	
	public final RxInboundHandler inboundController;
	
	public final RxOutboundHandler outboundController;
	
	/**
	 * 
	 * @param connection
	 */
	public DebugRxConnectionController(RxConnection connection,
			RxInboundHandler inboundController,
			RxOutboundHandler outboundController) {
		super();
		this.connection = connection;
		this.inboundController = inboundController;
		this.outboundController = outboundController;
	}

	@Override
	public RxConnection getRxConnection() {
		return connection;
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
