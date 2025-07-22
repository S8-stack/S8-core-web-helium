package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.RxConnectionController;
import com.s8.core.web.helium.rx.in.RxOutboundController;
import com.s8.core.web.helium.rx.out.RxInboundController;

/**
 * 
 * @author pierreconvert
 *
 */
public class Http1Connection extends RxConnectionController {

	private Http1Inbound inbound;

	private Http1Outbound outbound;

	private Http1ConnectionController controller;

	public Http1Connection(Http1Configuration configuration) {
		super();
		inbound = new Http1Inbound("server", this, configuration);
		outbound = new Http1Outbound("server", this, configuration);
	}

	public void bind(Http1ConnectionController controller) {
		this.controller = controller;
		controller.connection = this;
		
		this.inbound.controller = controller;
		this.outbound.controller = controller;
	}

	@Override
	protected void initialize() {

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
		rxConnection.receive();
		rxConnection.send();
	}

	public void close() {
		rxConnection.rx_initiateClosing();
	}
	

	@Override
	public RxInboundController getRxInboundController() {
		return inbound;
	}

	@Override
	public RxOutboundController getRxOutboundController() {
		return outbound;
	}

}
