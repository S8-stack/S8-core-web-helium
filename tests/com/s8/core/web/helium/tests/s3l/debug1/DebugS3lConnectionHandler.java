package com.s8.core.web.helium.tests.s3l.debug1;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lConnectionHandler;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lOutboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;

public abstract class DebugS3lConnectionHandler implements S3lConnectionHandler {


	public final S3lConnection connection;

	public final Queue<byte[]> queue;

	public final S3lInboundHandler inboundHandler;

	public final S3lOutboundHandler outboundHandler;




	public DebugS3lConnectionHandler(S3lConnection connection) {
		super();
		this.connection = connection;

		queue = new ConcurrentLinkedQueue<byte[]>();

		this.inboundHandler = new S3lInboundHandler(connection.getRxInboundHandler()) {


			@Override
			public int getRequiredInitialS3lBufferCapacity() {
				return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
			}


			@Override
			public void onReceived(ByteBuffer buffer) throws IOException {
				int n = buffer.limit();
				byte[] bytes = new byte[n];
				buffer.get(bytes);
				
				onMessageReceived(bytes);
			}
		};


		this.outboundHandler = new S3lOutboundHandler(connection.getS3lOutbound()) {


			@Override
			public int getRequiredInitialS3lBufferCapacity() {
				return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
			}

			@Override
			public void onSending(ByteBuffer buffer) {

				byte[] bytes = queue.poll(); // non blocking

				if(bytes != null) {
					int n = Math.min(buffer.remaining(), bytes.length);
					buffer.put(bytes, 0, n);	
				}
			}

		};

	}


	@Override
	public S3lConnection getS3lConnection() {
		return connection;
	}

	@Override
	public S3lInboundHandler getS3lInboundHandler() {
		return inboundHandler;
	}

	@Override
	public S3lOutboundHandler getS3lOutboundHandler() {
		return outboundHandler;
	}

	public void pushMessage(byte[] message) {
		queue.add(message);
		outboundHandler.s3lOutbound.rxOutbound.send();
	}
	
	
	public abstract void onMessageReceived(byte[] bytes);


}
