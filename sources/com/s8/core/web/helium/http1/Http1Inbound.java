package com.s8.core.web.helium.http1;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.http1.HTTP1_IOReactive.Result;
import com.s8.core.web.helium.http1.messages.HTTP1_Request;
import com.s8.core.web.helium.rx.RxInbound;


/**
 * 
 */
public class Http1Inbound implements HeInboundHandler {

	private final Http1Connection connection;
	
	final HeInbound rxInbound;
	
	
	Http1ConnectionController controller;


	/**
	 * incoming request
	 */
	private HTTP1_Request request;

	private HTTP1_IOReactive parsing;

	public Http1Inbound(HeInbound rxInbound, String name, Http1Connection connection, Http1Configuration configuration) {
		super();
		this.connection = connection;
		this.rxInbound = rxInbound;
		this.request = new HTTP1_Request();
		this.parsing = request.parse(); 
	}

	
	public void initialize() {
		
	}

	@Override
	public void onReceived(ByteBuffer buffer) {
		boolean isReceiving = true;
		while(isReceiving) {
			
			Result result = parsing.onBytes(buffer);
			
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
	public int getRequiredInitialBufferCapacity() {
		return RxInbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}


	@Override
	public void onReinitializing() {
		/* do nothing */
	}

}
