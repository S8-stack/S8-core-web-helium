package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;

/**
 * 
 * @author pierreconvert
 *
 */
public class Http1Connection implements RxConnectionHandler {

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
	public RxInboundHandler getRxInboundHandler() {
		return inbound;
	}

	@Override
	public RxOutboundHandler getRxOutboundHandler() {
		return outbound;
	}

}
