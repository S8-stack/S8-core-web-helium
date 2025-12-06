package com.s8.core.web.helium.http1;

import java.io.IOException;

import com.s8.core.web.helium.http1.HTTP1_IOReactive.Result;
import com.s8.core.web.helium.http1.messages.HTTP1_Request;
import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.rx.RxInboundController;

public class Http1Inbound implements RxInboundController {




	private final Http1Connection connection;
	
	private final RxInbound rxInbound;
	
	Http1ConnectionController controller;


	/**
	 * incoming request
	 */
	private HTTP1_Request request;

	private HTTP1_IOReactive parsing;

	public Http1Inbound(RxInbound rxInbound, String name, Http1Connection connection, Http1Configuration configuration) {
		super();
		this.rxInbound = rxInbound;
		this.connection = connection;

		this.request = new HTTP1_Request();
		this.parsing = request.parse(); 
	}

	
	public void initialize() {
		
	}

	@Override
	public void onReceived(int nBytes) {
		boolean isReceiving = true;
		while(isReceiving) {
			
			Result result = rxInbound.accessNetworkBuffer(buffer -> parsing.onBytes(buffer));
			
			switch(result) {

			case OK:
				controller.onReceivedRequest(request);

				// initiate new request parsing
				request = new HTTP1_Request();
				parsing = request.parse(); 	
				break;

			case ERROR:
				isReceiving = false;
				connection.close();
				break;
				
			case NEED_MORE_BYTES:
				isReceiving = false;
				break;
			}
		}
	}

	
	@Override
	public void onRemotelyClosed() {
		connection.close();
	}


	@Override
	public void onReceptionFailed(IOException exception) {
		connection.close();
	}


	public void receive() {
		rxInbound.receive();
	}


	@Override
	public RxInbound getInbound() {
		return rxInbound;
	}


	@Override
	public int getInitialBufferCapacity() {
		return RxInbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}

}
