package com.s8.core.web.helium.tests.s3l.debug1;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>DebugS3lConnectionHandler</h1>
 * <p>
 * Test-side handler of an S3L connection: a message queue drained into the
 * S3L application buffer on {@code onSending}, and every delivered buffer
 * handed as a byte array to {@link #onMessageReceived(byte[])}.
 * </p>
 * <p>
 * It is written against the generic {@link HeConnection} /
 * {@link HeConnectionHandler} contract (the S3L connection is an
 * {@code HeConnection}, exactly like the SSL one), so the same class serves
 * the server side (handler returned by the endpoint handler bound on
 * {@code StdS3lServer}) and the client side (handler returned by
 * {@code StdS3lClient.createS3lHandler}).
 * </p>
 */
public abstract class DebugS3lConnectionHandler implements HeConnectionHandler {


	/**
	 * the S3L connection this handler drives
	 */
	public final HeConnection connection;

	/**
	 * messages waiting to be written (thread-safe: pushed from any thread,
	 * drained on the endpoint loop)
	 */
	public final Queue<byte[]> queue;

	public final HeInboundHandler inboundHandler;

	public final HeOutboundHandler outboundHandler;


	/**
	 * @param connection the S3L connection (as given by the endpoint handler)
	 */
	public DebugS3lConnectionHandler(HeConnection connection) {
		super();
		this.connection = connection;

		queue = new ConcurrentLinkedQueue<byte[]>();

		this.inboundHandler = new HeInboundHandler() {

			/**
			 * Copy the whole delivered buffer and hand it to
			 * {@link DebugS3lConnectionHandler#onMessageReceived(byte[])}.
			 */
			@Override
			public void onReceived(ByteBuffer buffer) {
				int n = buffer.remaining();
				byte[] bytes = new byte[n];
				buffer.get(bytes);
				onMessageReceived(bytes);
			}

			@Override
			public void onReinitializing() {
			}

			/**
			 * No requirement: the S3L layer sizes its own buffers.
			 */
			@Override
			public int getRequiredInitialBufferCapacity() {
				return -1;
			}

			@Override
			public void onRemotelyClosed() throws IOException {
				System.out.println("[DebugS3lConnectionHandler] remotely closed");
			}

			@Override
			public void onReceptionFailed(IOException exception) throws IOException {
				System.err.println("[DebugS3lConnectionHandler] reception failed: " + exception.getMessage());
			}
		};


		this.outboundHandler = new HeOutboundHandler() {

			/**
			 * Drain as many whole queued messages as fit in the buffer. A message
			 * that does not fit stays queued and a new send is requested.
			 */
			@Override
			public void onSending(ByteBuffer buffer) {
				byte[] bytes;
				while((bytes = queue.peek()) != null && buffer.remaining() >= bytes.length) {
					buffer.put(bytes);
					queue.poll();
				}
				if(!queue.isEmpty()) { connection.send(); }
			}

			/**
			 * No requirement: the S3L layer sizes its own buffers.
			 */
			@Override
			public int getRequiredInitialBufferCapacity() {
				return -1;
			}

			@Override
			public void onSent(int nBytesWritten) {
			}

			@Override
			public void onRemotelyClosed() {
			}

			@Override
			public void onFailed(IOException exception) {
				System.err.println("[DebugS3lConnectionHandler] sending failed: " + exception.getMessage());
			}
		};
	}


	/**
	 * Queue a message and request sending on the connection. Thread-safe.
	 *
	 * @param message the bytes to send
	 */
	public void pushMessage(byte[] message) {
		queue.add(message);
		connection.send();
	}


	/**
	 * Called on the endpoint loop for every delivered buffer.
	 *
	 * @param bytes the application bytes received
	 */
	public abstract void onMessageReceived(byte[] bytes);


	@Override
	public void onBound() {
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
	}
}
