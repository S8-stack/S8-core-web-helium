package com.s8.core.web.helium.ssl.std;

import java.nio.ByteBuffer;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.utilities.HeUtilities;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.WARNING;

/**
 * Inbound part of the SSL_Endpoint
 * 
 * @author pc
 *
 */
public class StdSslInbound implements HeInbound, HeInboundHandler {

	/**
	 * Typical required APPLICATION_INPUT_STARTING_CAPACITY is 16704. Instead, we
	 * add security margin up to: 2^14+2^10 = 17408
	 */
	public final static int APPLICATION_INPUT_STARTING_CAPACITY = 17408;

	// private RxInbound base;

	final StdSslConnection sslConnection;


	final HeInbound rxInbound; 

	/**
	 * Local copy of the engine. Allocation managed ONLY by the connection (at SSL
	 * level)
	 */
	SSLEngine engine;

	public StdSslOutbound sslOutbound;

	/**
	 * Mostly left in READ mode
	 */
	private ByteBuffer applicationBuffer;

	boolean isVerbose = false;

	private HeInboundHandler handler;


	/** lock I/O operations on the application buffer */
	private final Object bufferLock = new Object();
	/**
	 * Preferred default initial size for the network buffer
	 */
	public int networkBufferSize;

	/**
	 * Preferred default initial size for the application buffer
	 */
	public int applicationBufferSize;
	
	private final Unwrapper unwrapper = new Unwrapper(this);

	/**
	 * 
	 * @param connection
	 * @param networkBufferSize
	 * @param applicationBufferSize
	 * @param isVerbose
	 * @param ctrl
	 */
	public StdSslInbound(StdSslConnection connection, HeInbound rxInbound, int networkBufferSize, int applicationBufferSize, boolean isVerbose) {
		super();

		this.sslConnection = connection;
		this.engine = connection.engine;

		this.rxInbound = rxInbound;

		this.networkBufferSize = networkBufferSize;
		this.applicationBufferSize = applicationBufferSize;
		this.isVerbose = isVerbose;
	}

	public void bind(HeInboundHandler handler) {
		this.handler = handler;
		//handler.inbound = this;
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		return networkBufferSize;
	}


	public void initialize() {

		//controller.initialize();


		/* <buffers> */
		/*
		 * Left in read mode outside retrieve state. So initialize with nothing to read
		 */
		synchronized (bufferLock) {

			applicationBuffer = ByteBuffer.allocate(applicationBufferSize);
			applicationBuffer.position(0);
			applicationBuffer.limit(0);
			/* </buffer> */

		}
	}

	@Override
	public String getName() {
		return rxInbound.getName();
	}

	@Override
	public void onReceived(ByteBuffer buffer)  {
		launchUnwrap();
	}



	/*
	 * public void unwrap() { new Process(new Unwrapping()).launch(); }
	 */

	/**
	 * ALWAYS drain to supply the upper layer with app data as EARLY as possible
	 */
	private void drain() {

		/*
		 * Trigger SSL_onReceived we ignore the fact that receiver can potentially read
		 * more bytes
		 */
		synchronized (bufferLock) {
			handler.onReceived(applicationBuffer);
		}
		/*
		 * /!\ since endPoint.onReceived read ALL data, nothing left, so clear
		 * application input buffer -> READ
		 */
		// applicationBuffer.clear();
	}



	public void launchUnwrap() {
		if(!sslConnection.isClosed) {
			unwrapper.launch();
		}
	}

	

	public byte[] readApplicationBuffer() {
		synchronized (bufferLock) {
			int n = applicationBuffer.limit();
			byte[] bytes = new byte[n];
			applicationBuffer.get(bytes);
			return bytes;
		}
	}

	/* <main> */

	SSLEngineResult unwrap() throws SSLException {

		SSLEngineResult result = null;

		/* switch application buffer into write mode */
		synchronized (bufferLock) {

			try {
				applicationBuffer.compact();
			} catch (IllegalArgumentException e) {
				e.printStackTrace();
				LOG.record(WARNING, StdSslInbound.class, null, "SSL_Inbound", LOG.format(e));
			}

			//result = rxInbound.unwrap(engine, applicationBuffer);
			//return engine.unwrap(networkBuffer, applicationBuffer);
			result = engine.unwrap(rxInbound.getBuffer(), applicationBuffer);

			/* switch back application buffer into read mode */
			applicationBuffer.flip();

		}

		if (isVerbose) {
			String name = getName();
			System.out.println("[SSL_Inbound] " + name + " :");
			System.out.println("\tunwrap result: " + result);
			System.out.println("\t" + name + " network buffer: " + rxInbound.composeBufferInfo());
			System.out.println("\t" + name + " application buffer: " + HeUtilities.printInfo(applicationBuffer));
			System.out.println("\n");
			LOG.record(DEBUG, StdSslInbound.class, null, "SSL_Inbound",
				name + " :",
				"unwrap result: " + result,
				name + " network buffer: " + rxInbound.composeBufferInfo(),
				name + " application buffer: " + HeUtilities.printInfo(applicationBuffer));
		}

		// drain as soon as bytes available

		if (result.bytesProduced() > 0) {
			drain();
		}

		return result;
	}

	
	void onSslClosedNotified() {
		sslConnection.onSslInitiatedClosure(HeEvent.SSL_CLOSE_NOTIFIED);		
	}

	
	/**
	 * An SSL close_notify message has been caught
	 */
	void onSslInterrupted(HeEvent e) {
		sslConnection.onSslInitiatedClosure(e);
	}



	/* </main> */


	/* <handles> */


	void runDelegated() {
		Runnable runnable;
		while ((runnable = engine.getDelegatedTask()) != null) {
			runnable.run();
		}
	}

	/**
	 * 
	 * @param in
	 */
	void handleApplicationBufferOverflow() {

		synchronized (bufferLock) {

			/**
			 * Could attempt to drain the destination (application) buffer of any already
			 * obtained data, but we'll just increase it to the size needed.
			 */

			/**
			 * From Javadoc: For example, unwrap() will return a
			 * SSLEngineResult.Status.BUFFER_OVERFLOW result if the engine determines that
			 * there is not enough destination buffer space available. Applications should
			 * call SSLSession.getApplicationBufferSize() and compare that value with the
			 * space available in the destination buffer, enlarging the buffer if necessary
			 */
			if (applicationBuffer.capacity() < engine.getSession().getApplicationBufferSize()) {

				/* new capacity first guess */
				int nc = 2 * applicationBuffer.capacity();

				/* required capacity */
				int sc = engine.getSession().getApplicationBufferSize() + applicationBuffer.remaining();

				while (nc < sc) {
					nc *= 2;
				}

				increaseApplicationBufferCapacity(nc);
			}
			/* application buffer is likely to be filled, so drain */
			else if (applicationBuffer.position() > applicationBuffer.capacity() / 2) {
				if (isVerbose) {
					System.out.print("[SSL_Inbound] skip application buffer capacity increase: too empty");
					LOG.record(DEBUG, StdSslInbound.class, null, "SSL_Inbound", "skip application buffer capacity increase: too empty");
				}
				/* should be drained by next unwrap call */
			}
			/*
			 * ... try to increase application buffer capacity, because no other apparent
			 * reasons
			 */
			else {
				/* new capacity first guess */
				int nc = 2 * applicationBuffer.capacity();

				increaseApplicationBufferCapacity(nc);
			}
		}
	}

	/**
	 * 
	 * @param in
	 * @return true if receive is required
	 */
	boolean handleNetworkBufferUnderflow() {

		/* inbound = network level (Rx) */
		HeByteBufferInfo networkBufferState = rxInbound.getBufferInfo();

		/**
		 *
		 */
		if (networkBufferState.capacity < engine.getSession().getPacketBufferSize()) {
			/* new capacity first guess */
			int nc = 2 * networkBufferState.capacity;

			/* required capacity */
			int sc = engine.getSession().getPacketBufferSize();

			while (nc < sc) {
				nc *= 2;
			}

			rxInbound.increaseBufferCapacity(nc);

			return false;
		}
		/* network buffer is likely to need more inbound data */
		else if (networkBufferState.remaining < networkBufferState.capacity / 2) {
			/* nothing to do */

			/* in any case, need to load more inbound data in networkBuffer */
			return true;
		} else {
			/* new capacity first guess */
			int nc = 2 * networkBufferState.capacity;
			rxInbound.increaseBufferCapacity(nc);

			return false;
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
	void increaseApplicationBufferCapacity(int capacity) {
		synchronized (bufferLock) {
			if (capacity > applicationBuffer.capacity()) {

				/* allocate new buffer */
				ByteBuffer extendedBuffer = ByteBuffer.allocate(capacity);

				/* copy remaining content (buffer is in READ mode) */
				extendedBuffer.put(applicationBuffer);

				/* replace */
				applicationBuffer = extendedBuffer;

				/* buffer is now in READ mode */
				applicationBuffer.flip();
			}
		}
	}

	@Override
	public void receive() {
		rxInbound.receive();
	}


	@Override
	public ByteBuffer getBuffer() {
		return applicationBuffer;
	}

	@Override
	public HeByteBufferInfo getBufferInfo() {
		return new HeByteBufferInfo(applicationBuffer);
	}

	@Override
	public String composeBufferInfo() {
		return HeUtilities.printInfo(applicationBuffer);
	}

	@Override
	public void increaseBufferCapacity(int nc) {
		// TODO Auto-generated method stub

	}

	@Override
	public boolean hasRemaingNetworkBytes() {
		// TODO Auto-generated method stub
		return false;
	}


	@Override
	public void onReinitializing() {
		// TODO Auto-generated method stub

	}

	@Override
	public byte[] purgeBytes() {
		applicationBuffer.clear();
		return new byte[0];
	}


	/* </utilities> */
}
