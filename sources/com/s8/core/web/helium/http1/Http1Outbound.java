package com.s8.core.web.helium.http1;

import java.io.IOException;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedDeque;

import com.s8.core.web.helium.http1.HTTP1_IOReactive.Result;
import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.rx.RxOutboundController;

public class Http1Outbound implements RxOutboundController {

	/**
	 * Typical required NETWORK_OUTPUT_STARTING_CAPACITY is 16709. Instead, we add
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int NETWORK_OUTPUT_STARTING_CAPACITY = 17408;

	private final Http1Connection connection;
	
	private final RxOutbound rxOutbound;

	private Queue<HTTP1_Response> queue;

	private HTTP1_IOReactive composing;

	Http1ConnectionController controller;

	public Http1Outbound(RxOutbound rxOutbound, String name, Http1Connection connection, Http1Configuration configuration) {
		super();
		this.rxOutbound = rxOutbound;
		this.connection = connection;
		queue = new ConcurrentLinkedDeque<>();
	}

	public void initialize() {

	}

	/**
	 * 
	 * @param response
	 */
	public void push(HTTP1_Response response) {
		queue.add(response);

		// notify that there is data to be sent and start asynchronously
		connection.resume();
	}

	private void pull() {
		if (composing == null) {
			HTTP1_Response response = queue.poll();
			if (response != null) {
				composing = response.compose();
			}
		}
	}

	@Override
	public void onPreSending() {
		pull();

		boolean isSending = composing != null;
		while (isSending) {

			Result result = rxOutbound.accessNetworkBuffer(buffer -> composing.onBytes(buffer));

			switch (result) {
			case OK:
				composing = null;
				pull();
				isSending = composing != null;
				break;

			case ERROR:
				isSending = false;
				connection.close();
				break;

			case NEED_MORE_BYTES:
				isSending = false;
				break;
			}
		}
	}

	@Override
	public void onPostSending(int nBytesWritten) throws IOException {
	}

	@Override
	public void onRemotelyClosed() {
		connection.close();
	}

	@Override
	public void onFailed(IOException exception) {
		connection.close();
	}

	public void send() {
		rxOutbound.send();
	}

	@Override
	public RxOutbound getOutbound() {
		return rxOutbound;
	}

	@Override
	public int getInitialBufferCapacity() {
		return RxOutbound.DEFAULT_INITIAL_BUFFER_CAPACITY;
	}

}
