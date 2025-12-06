package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionController;
import com.s8.core.web.helium.rx.RxInboundController;
import com.s8.core.web.helium.rx.RxOutboundController;

/**
 * 
 * @author pierreconvert
 *
 */
public class Http1Connection implements RxConnectionController {

	private final RxConnection rxConnection;
	
	private final Http1Inbound inbound;

	private final Http1Outbound outbound;

	private Http1ConnectionController controller;

	public Http1Connection(RxConnection rxConnection, Http1Configuration configuration) {
		super();
		this.rxConnection = rxConnection;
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
		rxConnection.receive();
		rxConnection.send();
	}

	public void close() {
		rxConnection.rx_initiateClosing();
	}
	

	@Override
	public RxConnection getRxConnection() {
		return rxConnection;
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
