package com.s8.core.web.helium.http1;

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

	private final Http1Configuration configuration;

	/** number of bytes read for the current request */
	private int requestHeadSize = 0;

	public Http1Inbound(HeInbound rxInbound, String name, Http1Connection connection, Http1Configuration configuration) {
		super();
		this.connection = connection;
		this.configuration = configuration;
		this.rxInbound = rxInbound;
		this.request = new HTTP1_Request();
		this.parsing = request.parse(); 
	}

	
	public void initialize() {
		connection.armTimeout(configuration.requestTimeout);
	}

	@Override
	public void onReceived(ByteBuffer buffer) {
		try {
			if(parse(buffer)) {
				/* pull model: the layer below stops reading until it is asked for more */
				receive();
			}
			else {
				connection.close();
			}
		}
		catch(RuntimeException exception) {
			/* typically, a malformed header */
			connection.close();
		}
	}


	/**
	 * 
	 * @return false if the connection must be closed
	 */
	private boolean parse(ByteBuffer buffer) {
		while(true) {

			int position = buffer.position();
			Result result = parsing.onBytes(buffer);
			requestHeadSize += buffer.position() - position;

			if(requestHeadSize > configuration.maxRequestHeadSize) { return false; }

			switch(result) {

			case OK:
				controller.onReceivedRequest(request);

				// initiate new request parsing
				request = new HTTP1_Request();
				parsing = request.parse();
				requestHeadSize = 0;
				connection.armTimeout(configuration.requestTimeout);

				if(connection.getPendingResponseCount() > configuration.maxPendingResponses) { return false; }
				break;

			case ERROR: return false;

			case NEED_MORE_BYTES: return true;
			}
		}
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
