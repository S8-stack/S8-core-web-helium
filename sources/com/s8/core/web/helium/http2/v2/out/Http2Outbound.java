package com.s8.core.web.helium.http2.v2.out;

import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.http2.v1.Http2Connection;
import com.s8.core.web.helium.http2.v1.in.Http2Inbound;
import com.s8.core.web.helium.http2.v2.HTTP2_Error;
import com.s8.core.web.helium.ssl.SslOutbound;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;


/**
 * 
 */
public class Http2Outbound implements SslOutboundHandler {

	final Http2Connection connection;
	
	final SslOutbound sslOutbound;

	/** direct cache of the othe side of the connection (managed by connection) */
	public Http2Inbound inbound;

	private boolean isVerbose;

	private SendFunction reactFunc;

	private final Queue<SendFrame> queue;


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
			
			 boolean isRunning = true;
			 
			 /* initialize if required, or keep previously run function which has not been exhausted */
			 if(reactFunc == null) { reactFunc = queue.poll(); }
			
			// boolean DEBUG_bundled = true;
			while (isRunning && reactFunc != null && buffer.hasRemaining() /* && DEBUG_bundled */) {
				
				/* react func */
				int result = reactFunc.write(buffer);
				 
				if((result & SendFunction.MOVE_NEXT) != 0) { 
					reactFunc = queue.poll();
					isRunning = true;
				}
				
				if((result & SendFunction.STOP) != 0) { isRunning = false; }
				
				if((result & SendFunction.STOP_AND_GET_MORE_BUFFER_SPACE) != 0) { 
					isRunning = false;
					connection.resumeSending();
				}
				
				if((result & SendFunction.THROW_ERROR) != 0) { 
					if (isVerbose) {
						String message = HTTP2_Error.read(result >> 8);
						System.out.println("[HTTP2_Outbound] failed on HTTP2 error: " + message);
					}
					isRunning = false;
					connection.close();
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
	
	
	
	

	
	/**
	 * 
	 * @param frame
	 */
	public void push(SendFrame frame) {
		queue.add(frame);

		// notify that there is data to be sent and start asynchronously
		connection.resumeSending();
	}

	@Override
	public void onHandshakingCompleted() {
		// nothing to do
	}



}
