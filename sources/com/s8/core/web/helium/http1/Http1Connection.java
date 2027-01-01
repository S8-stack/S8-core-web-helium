package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.http1.messages.HTTP1_Response;

/**
 * 
 * @author pierreconvert
 *
 */
public class Http1Connection implements HeConnectionHandler {

	
	private final HeConnection handledConnection;
	
	private final Http1Inbound inbound;

	private final Http1Outbound outbound;

	private Http1ConnectionController controller;

	public Http1Connection(HeConnection rxConnection, Http1Configuration configuration) {
		super();
		this.handledConnection = rxConnection;
		inbound = new Http1Inbound(rxConnection.getInbound(), "server", this, configuration);
		outbound = new Http1Outbound(rxConnection.getOutbound(), "server", this, configuration);
	}
	

	public void bind(Http1ConnectionController controller) {
		this.controller = controller;
		controller.connection = this;
		
		this.inbound.controller = controller;
		this.outbound.controller = controller;
	}

	@Override
	public void initialize() {

		controller.initialize();

		inbound.initialize();
		outbound.initialize();

	}
	

	public void push(HTTP1_Response response) {
		outbound.push(response);
	}
	
	
	//public abstract void onReceivedRequest(HTTP1_Request request);

	public void resume() {
		// inbound.receive();
		// outbound.send();
		handledConnection.receive();
		handledConnection.send();
	}

	void armTimeout(long delay) {
		handledConnection.armTimeout(delay);
	}


	int getPendingResponseCount() {
		return outbound.getPendingCount();
	}


	public void close() {
		handledConnection.close();
	}
	


	@Override
	public HeInboundHandler getInboundHandler() {
		return inbound;
	}


	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outbound;
	}


	@Override
	public void onBound() {
		/* do nothing */
	}


	@Override
	public void onClosed(HeEvent event) {
		// TODO Auto-generated method stub
		
	}

}
