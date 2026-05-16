package com.s8.core.web.helium.tests.s3l.debug1;

import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

public abstract class DebugS3lConnectionHandler implements SslConnectionHandler {


	public final SslConnection connection;

	public final Queue<byte[]> queue;

	public final SslInboundHandler inboundHandler;

	public final SslOutboundHandler outboundHandler;




	public DebugS3lConnectionHandler(SslConnection connection) {
		super();
		this.connection = connection;

		queue = new ConcurrentLinkedQueue<byte[]>();

		this.inboundHandler = new SslInboundHandler(connection.getInbound()) {


			@Override
			public void onReceived(ByteBuffer buffer) {
				int n = buffer.limit();
				byte[] bytes = new byte[n];
				buffer.get(bytes);
				
				onMessageReceived(bytes);
			}

			@Override
			public void onReinitializing() {
			}
		};


		this.outboundHandler = new SslOutboundHandler(connection.getOutbound()) {

			@Override
			public void onSending(ByteBuffer buffer) {

				byte[] bytes = queue.poll(); // non blocking

				if(bytes != null) {
					int n = Math.min(buffer.remaining(), bytes.length);
					buffer.put(bytes, 0, n);	
				}
			}

			@Override
			public void onHandshakingCompleted() {
			}

			@Override
			public void onReinitializing() {
			}

		};

	}

	
	public void pushMessage(byte[] message) {
		queue.add(message);
		outboundHandler.sslOutbound.send();
	}
	
	
	public abstract void onMessageReceived(byte[] bytes);

	@Override
	public void onBound() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public SslInboundHandler getSslInboundHandler() {
		return inboundHandler;
	}

	@Override
	public SslOutboundHandler getSslOutboundHandler() {
		return outboundHandler;
	}

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}
	
}
