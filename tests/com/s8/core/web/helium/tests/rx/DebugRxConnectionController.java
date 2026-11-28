package com.s8.core.web.helium.tests.rx;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * 
 */
public class DebugRxConnectionController implements HeConnectionHandler {
	
	public HeConnection handledConnection;
	
	public final HeInboundHandler inboundController;
	
	public final HeOutboundHandler outboundController;
	
	/**
	 * 
	 * @param rxConnection
	 */
	public DebugRxConnectionController(HeConnection connection,
			HeInboundHandler inboundController,
			HeOutboundHandler outboundController) {
		super();
		
		this.handledConnection = connection;
		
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
	public void onBound() {
		/* nothing */
	}

}
