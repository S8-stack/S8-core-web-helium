package com.s8.core.web.helium.tests.rx;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * 
 */
public class DebugRxConnectionController extends HeConnectionHandler {
	
	
	public final HeInboundHandler inboundController;
	
	public final HeOutboundHandler outboundController;
	
	/**
	 * 
	 * @param rxConnection
	 */
	public DebugRxConnectionController(HeConnection connection,
			HeInboundHandler inboundController,
			HeOutboundHandler outboundController) {
		super(connection);
		
		this.inboundController = inboundController;
		this.outboundController = outboundController;
	}

	

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}

	
	@Override
	public HeInboundHandler getInboundHandler() {
		return inboundController;
	}
	
	
	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outboundController;
	}



	@Override
	protected void onBound() {
		// TODO Auto-generated method stub
		
	}

}
