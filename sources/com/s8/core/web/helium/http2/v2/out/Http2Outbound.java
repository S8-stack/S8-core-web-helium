package com.s8.core.web.helium.http2.v2.out;


import static com.s8.core.web.helium.http2.v2.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.v2.InternalMessage.STOP;
import static com.s8.core.web.helium.http2.v2.InternalMessage.STOP_AND_GET_MORE_BUFFER_SPACE;
import static com.s8.core.web.helium.http2.v2.InternalMessage.THROW_ERROR;

import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.http2.v2.HTTP2_Error;
import com.s8.core.web.helium.http2.v2.Http2ConnectionV2;
import com.s8.core.web.helium.http2.v2.in.Http2Inbound;
import com.s8.core.web.helium.http2.v2.out.frames.SendFrame_PING;
import com.s8.core.web.helium.http2.v2.out.hpack.HPACK_Encoder;
import com.s8.core.web.helium.ssl.SslOutbound;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;


/**
 * 
 */
public class Http2Outbound implements SslOutboundHandler {

	public final Http2ConnectionV2 connection;

	final SslOutbound sslOutbound;

	/** direct cache of the othe side of the connection (managed by connection) */
	public Http2Inbound inbound;
	

	public final HPACK_Encoder encoder;
	

	private boolean isVerbose;

	private Http2OutboundOperation reactFunc;

	private final Queue<Http2OutboundOperation> queue;


	public Http2Outbound(String name, Http2ConnectionV2 connection, SslOutbound outbound, HPACK_Encoder encoder, boolean isVerbose) {
		super();
		this.connection = connection;
		this.sslOutbound = outbound;
		this.encoder = encoder;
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
				int result = reactFunc.process(buffer);

				switch(result & 0xff) {

				case MOVE_NEXT : {
					reactFunc = queue.poll();
					isRunning = true;
				} break;

				case STOP : { isRunning = false; } break;

				case STOP_AND_GET_MORE_BUFFER_SPACE : { 
					isRunning = false;
					connection.resumeSending();
				} break;

				case THROW_ERROR : {
					if (isVerbose) {
						String message = HTTP2_Error.read(result >> 8);
						System.out.println("[HTTP2_Outbound] failed on HTTP2 error: " + message);
					}
					isRunning = false;
					connection.close();
				} break;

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
	public void pushOp(Http2OutboundOperation frame) {
		queue.add(frame);

		// notify that there is data to be sent and start asynchronously
		connection.resumeSending();
	}

	@Override
	public void onHandshakingCompleted() {
		// nothing to do
	}
	
	
	
	
	/**
	 * Send a PING Frame
	 * @param streamIdentifier
	 * @param isAcknoledging
	 * @param data
	 */
	public void sendFrame_PING(int streamIdentifier, boolean isAcknoledging, byte[] data) {
		pushOp(new SendFrame_PING(this, streamIdentifier, isAcknoledging, data));
	}



}
