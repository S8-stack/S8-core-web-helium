package com.s8.core.web.helium.tests.rx;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionController;
import com.s8.core.web.helium.rx.RxInboundController;
import com.s8.core.web.helium.rx.RxOutboundController;


/**
 * 
 */
public class DebugRxConnectionController implements RxConnectionController {
	
	public final RxConnection connection;
	
	public final RxInboundController inboundController;
	
	public final RxOutboundController outboundController;
	
	/**
	 * 
	 * @param connection
	 */
	public DebugRxConnectionController(RxConnection connection,
			RxInboundController inboundController,
			RxOutboundController outboundController) {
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
	public RxInboundController getRxInboundController() {
		return inboundController;
	}
	
	
	@Override
	public RxOutboundController getRxOutboundController() {
		return outboundController;
	}

}
