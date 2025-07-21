package com.s8.core.web.helium.ssl.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.rx.RxOutboundHandler;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.in.SslInbound;
import com.s8.core.web.helium.utilities.HeUtilities;

/**
 * <p>
 * SSL_Outbound
 * </p>
 * <p>
 * SSL_Outbound is a state machine. States are called <code>Mode</code>
 * </p>
 * 
 * @author pc
 *
 */
public class SslOutbound extends RxOutboundHandler {

	/**
	 * Typical required NETWORK_OUTPUT_STARTING_CAPACITY is 16709. Instead, we add
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int NETWORK_OUTPUT_STARTING_CAPACITY = 17408;

	/**
	 * Typical required APPLICATION_OUTPUT_STARTING_CAPACITY is 16704. Instead, we
	 * add security margin up to: 2^14+2^10 = 17408. Replace by 2^15 (for beauty
	 * purposes)
	 */
	public final static int APPLICATION_OUTPUT_STARTING_CAPACITY = 17408;

	/** lock I/O operations on the application buffer */
	private final Object bufferLock = new Object();

	final SslConnection sslConnection;

	/**
	 * Local copy of the engine. Allocation managed ONLY by the connection (at SSL
	 * level)
	 */
	SSLEngine engine;

	/**
	 * Application buffer is left in WRITE mode.
	 */
	private ByteBuffer applicationBuffer;

	boolean isVerbose = false;

	public SslInbound sslInbound;

	private SslOutboundHandler handler;

	private final AtomicBoolean isLoopRunning = new AtomicBoolean(false);

	final Queue<Step> steps = new ConcurrentLinkedQueue<Step>();

	/**
	 * Preferred default initial size for the network buffer
	 */
	public int networkBufferSize;

	/**
	 * Preferred default initial size for the application buffer
	 */
	public int applicationBufferSize;

	/**
	 * 
	 * @param channel
	 */
	public SslOutbound(SslConnection connection, int networkBufferSize, int applicationBufferSize,
			boolean isVerbose) {
		super();

		this.sslConnection = connection;
		this.engine = connection.engine;

		this.networkBufferSize = networkBufferSize;
		this.applicationBufferSize = applicationBufferSize;
		this.isVerbose = isVerbose;

	}

	public void bind(SslOutboundHandler handler) {
		this.handler = handler;
		handler.sslOutbound = this;
		handler.onBound();
	}

	@Override
	public void onBound() {
		rxOutbound.initialBufferCapacity = networkBufferSize;
	}

	public void initialize() {

		/* <buffers> */
		/*
		 * Left in read mode outside retrieve state. So initialize with nothing to read
		 */
		synchronized (bufferLock) {
			applicationBuffer = ByteBuffer.allocate(applicationBufferSize);
			applicationBuffer.position(0);
			applicationBuffer.limit(0);
		}
		/* </buffer> */

		handler.initialize();

	}

	@Override
	public void onPreSending() throws IOException {
		ssl_launchWrap();
	}

	@Override
	public void onPostSending(int nBytesWritten) throws IOException {
		ssl_launchWrap();
	}

	@Override
	public void onRemotelyClosed() {
		sslConnection.isClosed = true;
		steps.add(new Close(this));
	}

	@Override
	public void onFailed(IOException exception) {
		if (isVerbose) {
			exception.printStackTrace();
		}
		sslConnection.isClosed = true;
		steps.add(new Close(this));
	}

	public String getName() {
		return rxOutbound.name;
	}


	/**
	 * Key entry point
	 */
	public void ssl_launchWrap() {

		steps.add(new Wrap(this));

		/* Cannot enter the loop while it is running */
		if (isLoopRunning.compareAndSet(false, true)) {

			Step step = null;

			while (isLoopRunning.get()) {

				step = steps.poll();

				/* perform operation */
				step.take();

				/** Cannot exit the loop as long as tasks have not been exhausted */
				isLoopRunning.set(!steps.isEmpty());
				/* |<-- THREAD 2 */
			}

			if (isVerbose) {
				System.out.println("[SSL_Outbound] " + getName() + " Exiting run...");
			}
		}
	}

	/* commands */

	public void pump() {

		/* peform the "pumping" operation */
		handler.onSending();
	}

	public void writeApplicationBuffer(byte[] bytes) {
		synchronized (bufferLock) {
			int n = Math.min(applicationBuffer.remaining(), bytes.length);
			applicationBuffer.put(bytes, 0, n);
		}
	}

	/* <main> */

	/**
	 * Elementary wrap
	 * 
	 * @return
	 * @throws SSLException
	 */
	SSLEngineResult wrap() throws SSLException {

		/* Actually wrapping... */
		applicationBuffer.flip();

		SSLEngineResult result = rxOutbound.wrap(engine, applicationBuffer);

		/*
		 * if(!hasProducedBytes && result.bytesProduced() > 0) { hasProducedBytes =
		 * true; }
		 */

		applicationBuffer.compact();

		if (isVerbose) {
			System.out.println("[SSL_Outbound] " + getName() + " :");
			System.out.println("\tunwrap result: " + result);
			System.out.println("\tnetwork buffer: " + rxOutbound.composeBufferInfo());
			System.out.println("\tapplication buffer: " + HeUtilities.printInfo(applicationBuffer));
			System.out.println("\n");
		}

		return result;
	}

	public int getNetworkBufferPosition() {
		return rxOutbound.getNetworkBufferPosition();
	}

	public int getApplicationBufferPosition() {
		synchronized (bufferLock) {
			return applicationBuffer.position();
		}
	}


	/* </main> */

	/* <handles> */

	/**
	 * Synchronous to make code easier (stability > performance)
	 */
	void runDelegatedTasks() {
		Runnable runnable;
		while ((runnable = engine.getDelegatedTask()) != null) {
			runnable.run();
		}
	}

	/**
	 * From Javadoc: For example, unwrap() will return a
	 * SSLEngineResult.Status.BUFFER_OVERFLOW result if the engine determines that
	 * there is not enough destination buffer space available. Applications should
	 * call SSLSession.getApplicationBufferSize() and compare that value with the
	 * space available in the destination buffer, enlarging the buffer if necessary
	 */
	boolean handleNetworkBufferOverflow() {

		/**
		 * Could attempt to drain the destination (application) buffer of any already
		 * obtained data, but we'll just increase it to the size needed.
		 */

		HeByteBufferInfo networkBufferInfo = rxOutbound.getNetworkBufferInfo();

		if (networkBufferInfo.capacity < engine.getSession().getPacketBufferSize()) {

			/* new capacity first guess */
			int nc = 2 * networkBufferInfo.capacity;

			/* required capacity */
			int sc = engine.getSession().getPacketBufferSize() + networkBufferInfo.remaining;

			while (nc < sc) {
				nc *= 2;
			}

			rxOutbound.increaseNetworkBufferCapacity(nc);

			return false; /* no sending required */
		}
		/* application buffer is likely to be filled, so drain */
		else if (networkBufferInfo.position > networkBufferInfo.capacity / 2) {

			return true; /* require sending */
		}
		/*
		 * ... try to increase application buffer capacity, because no other apparent
		 * reasons
		 */
		else {
			/* new capacity first guess */
			int nc = 2 * networkBufferInfo.capacity;

			increaseApplicationBufferCapacity(nc);

			return false; /* no sending required */
		}
	}

	void handleApplicationBufferUnderflow() {

		synchronized (bufferLock) {

			/**
			 *
			 */
			if (applicationBuffer.capacity() < engine.getSession().getApplicationBufferSize()) {
				/* new capacity first guess */
				int nc = 2 * applicationBuffer.capacity();

				/* required capacity */
				int sc = engine.getSession().getPacketBufferSize();

				while (nc < sc) {
					nc *= 2;
				}

				increaseApplicationBufferCapacity(nc);

			}
			/* application buffer is likely to need more incoming data */
			else if (applicationBuffer.position() < applicationBuffer.capacity() / 2) {
				/* nothing to do */
			} else {
				/* new capacity first guess */
				int nc = 2 * applicationBuffer.capacity();
				increaseApplicationBufferCapacity(nc);
			}

		}
	}

	void printBufferInfo() {
		if (isVerbose) {
			System.out.println("\t\t * application buffer: " + HeUtilities.printInfo(applicationBuffer));
			System.out.println("\t\t * network buffer: " + rxOutbound.composeBufferInfo());
		}
	}

	/* </handles> */

	/* <utilities> */

	/**
	 * Compares <code>sessionProposedCapacity<code> with buffer's capacity. If
	 * buffer's capacity is smaller, returns a buffer with the proposed capacity. If
	 * it's equal or larger, returns a buffer with capacity twice the size of the
	 * initial one.
	 *
	 * @param buffer                  - the buffer to be enlarged.
	 * @param sessionProposedCapacity - the minimum size of the new buffer, proposed
	 *                                by {@link SSLSession}.
	 * @return A new buffer with a larger capacity.
	 */
	public void increaseApplicationBufferCapacity(int capacity) {

		synchronized (bufferLock) {

			if (capacity > applicationBuffer.capacity()) {
				/* allocate new buffer */
				ByteBuffer extendedBuffer = ByteBuffer.allocate(capacity);

				/* switch application buffer to READ mode */
				applicationBuffer.flip();

				/* copy remaining content */
				// extendedBuffer.put(applicationBuffer);

				/* replace (application buffer is in WRITE mode) */
				applicationBuffer = extendedBuffer;
			}
		}
	}

	/* </utilities> */

}
