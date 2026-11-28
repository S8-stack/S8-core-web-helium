package com.s8.core.web.helium.tests.s3l.debug1;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.ssl.SslConnection;

public abstract class DebugS3lConnectionHandler implements HeConnectionHandler {


	public final SslConnection connection;

	public final Queue<byte[]> queue;

	public final HeInboundHandler inboundHandler;

	public final HeOutboundHandler outboundHandler;




	public DebugS3lConnectionHandler(SslConnection connection) {
		super();
		this.connection = connection;

		queue = new ConcurrentLinkedQueue<byte[]>();

		this.inboundHandler = new HeInboundHandler() {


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

			@Override
			public int getRequiredInitialBufferCapacity() {
				// TODO Auto-generated method stub
				return 0;
			}

			@Override
			public void onRemotelyClosed() throws IOException {
				// TODO Auto-generated method stub
				
			}

			@Override
			public void onReceptionFailed(IOException exception) throws IOException {
				// TODO Auto-generated method stub
				
			}
		};


		this.outboundHandler = new HeOutboundHandler() {

			@Override
			public void onSending(ByteBuffer buffer) {

				byte[] bytes = queue.poll(); // non blocking

				if(bytes != null) {
					int n = Math.min(buffer.remaining(), bytes.length);
					buffer.put(bytes, 0, n);	
				}
			}


			@Override
			public int getRequiredInitialBufferCapacity() {
				// TODO Auto-generated method stub
				return 0;
			}

			@Override
			public void onSent(int nBytesWritten) {
				// TODO Auto-generated method stub
				
			}

			@Override
			public void onRemotelyClosed() {
				// TODO Auto-generated method stub
				
			}

			@Override
			public void onFailed(IOException exception) {
				// TODO Auto-generated method stub
				
			}

		};

	}

	
	public void pushMessage(byte[] message) {
		queue.add(message);
		outboundHandler.outbound.send();
	}
	
	
	public abstract void onMessageReceived(byte[] bytes);

	@Override
	public void onBound() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public HeInboundHandler getInboundHandler() {
		return inboundHandler;
	}

	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outboundHandler;
	}

	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}
	
}
