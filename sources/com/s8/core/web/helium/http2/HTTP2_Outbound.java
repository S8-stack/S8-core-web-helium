package com.s8.core.web.helium.http2;

import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.http2.frames.HTTP2_Frame;
import com.s8.core.web.helium.http2.frames.SendingFrameHeader;
import com.s8.core.web.helium.http2.utilities.SendingPreface;
import com.s8.core.web.helium.ssl.out.SslOutboundController;

public class HTTP2_Outbound extends SslOutboundController {

	private final HTTP2_Connection connection;

	/** direct cache of the othe side of the connection (managed by connection) */
	HTTP2_Inbound inbound;

	private boolean isVerbose;

	private HTTP2_IOReactive state;

	private Queue<HTTP2_Frame> queue;

	private boolean isStateAlive;

	public HTTP2_Outbound(String name, HTTP2_Connection connection, Http2Configuration configuration) {
		super();
		this.connection = connection;
		this.isVerbose = configuration.isHTTP2Verbose;
		/*
		 * Lock free queue implementing Atomic control new algos
		 */
		queue = new ConcurrentLinkedQueue<>();

	}
	

	public void http2_initialize() {

		if (connection.isServerSide()) {
			setState(new SendingFrameHeader(this));
		} else {
			setState(new SendingPreface(this));
		}
	}

	public void setState(HTTP2_IOReactive state) {
		this.state = state;

		// state is alive by default when just set
		isStateAlive = true;
	}

	public HTTP2_Frame next() {
		return queue.poll();
	}

	public void setAlive(boolean stateFlag) {
		isStateAlive = stateFlag;
	}

	public boolean isVerbose() {
		return isVerbose;
	}
	

	@Override
	protected void onBound() {
		// TODO Auto-generated method stub
		
	}


	@Override
	protected void initialize() {
		// TODO Auto-generated method stub
		
	}
	
	@Override
	public void onReinitializing() {
		http2_initialize();
	}

	@Override
	public void onSending(ByteBuffer buffer) {
		try {
			// fresh new start!!
			isStateAlive = true;
			boolean isRunning = true;
			// boolean DEBUG_bundled = true;
			while (isRunning && buffer.hasRemaining() && isStateAlive /* && DEBUG_bundled */) {
				HTTP2_Error error = state.on(buffer);
				if (error != HTTP2_Error.NO_ERROR) {
					connection.close();
					isRunning = false;
				}
				// DEBUG_bundled = false;
			}
			if (isVerbose) {
				System.out.println("[HTTP2_Outbound] flush......");
			}

		} catch (Throwable throwable) {
			if (isVerbose) {
				throwable.printStackTrace();
			}
			connection.close();
		}
	}

	public void push(HTTP2_Frame frame) {
		queue.add(frame);

		// notify that there is data to be sent and start asynchronously
		connection.resumeSending();
	}

	@Override
	public void onHandshakingCompleted() {
		// nothing to do
	}



}
