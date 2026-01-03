package com.s8.core.web.helium.http2.v1.out;

import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.http2.v1.Http2Connection;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_Frame;
import com.s8.core.web.helium.http2.v1.in.Http2Inbound;
import com.s8.core.web.helium.ssl.SslOutbound;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

public class Http2Outbound implements SslOutboundHandler {

	final Http2Connection connection;
	
	final SslOutbound sslOutbound;

	/** direct cache of the othe side of the connection (managed by connection) */
	public Http2Inbound inbound;

	private boolean isVerbose;

	private ReactiveFunction reactFunc;

	Queue<HTTP2_Frame> queue;


	public Http2Outbound(String name, Http2Connection connection, SslOutbound outbound, boolean isVerbose) {
		super();
		this.connection = connection;
		this.sslOutbound = outbound;
		this.isVerbose = isVerbose;
		/*
		 * Lock free queue implementing Atomic control new algos
		 */
		queue = new ConcurrentLinkedQueue<>();

	}
	

	public void initialize() {

		if (!connection.isServerSide()) {
			reactFunc = new SendPreface(this);
		}
	}

	

	
	public boolean isVerbose() {
		return isVerbose;
	}
	
	
	@Override
	public void onReinitializing() {
		initialize();
	}

	@Override
	public void onSending(ByteBuffer buffer) {
		try {
			// fresh new start!!
			
			 if(reactFunc ==null) {
				 reactFunc = new SendFrameHeader(this);
			}
			
			// boolean DEBUG_bundled = true;
			while (reactFunc != null && buffer.hasRemaining() /* && DEBUG_bundled */) {
				
				/* react func */
				reactFunc = reactFunc.apply(buffer);
				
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

	
	/**
	 * 
	 * @param frame
	 */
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
