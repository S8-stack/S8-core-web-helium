package com.s8.core.web.helium.ssl.std;

import java.nio.ByteBuffer;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.utilities.HeUtilities;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;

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
public class StdSslOutbound implements HeOutbound, HeOutboundHandler {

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

	final StdSslConnection sslConnection;
	

	final HeOutbound rxOutbound;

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

	public StdSslInbound sslInbound;

	private HeOutboundHandler handler;


	/**
	 * Preferred default initial size for the network buffer
	 */
	public int networkBufferSize;

	/**
	 * Preferred default initial size for the application buffer
	 */
	public int applicationBufferSize;
	
	
	
	private final Wrapper wrapper = new Wrapper(this);

	/**
	 * Upper bound for what a record adds to its payload: header (5), IV (16), MAC (48)
	 * and padding (16) for the oldest cipher suites. It is 22 in TLS 1.3.
	 */
	private final static int MAX_RECORD_OVERHEAD = 85;

	/** maximum number of application bytes in a record */
	private final int maxRecordPayload;

	/**
	 * 
	 * @param channel
	 */
	public StdSslOutbound(StdSslConnection connection, HeOutbound outbound, int networkBufferSize, int applicationBufferSize, int outboundPacketSize, boolean isVerbose) {
		super();

		this.sslConnection = connection;
		this.engine = connection.engine;

		this.rxOutbound = outbound;
		
		this.networkBufferSize = networkBufferSize;
		this.applicationBufferSize = applicationBufferSize;
		this.isVerbose = isVerbose;
		this.maxRecordPayload = Math.max(1, outboundPacketSize - MAX_RECORD_OVERHEAD);

	}

	
	
	public void bind(HeOutboundHandler handler) {
		this.handler = handler;
		//handler.sslOutbound = this;
	}
	
	
	@Override
	public int getRequiredInitialBufferCapacity() {
		return networkBufferSize;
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
	}
	

	@Override
	public void onSending(ByteBuffer buffer) {
		launchWrap();
	}

	@Override
	public void onSent(int nBytesWritten) {
		launchWrap();
	}

	
	

	@Override
	public void send() {
		rxOutbound.send();
	}


	public String getName() {
		return rxOutbound.getName();
	}

	/**
	 * Key entry point
	 */
	public void launchWrap() {
		wrapper.launch();
	}

	/* commands */

	public void pump() {

		/* peform the "pumping" operation */
		synchronized (bufferLock) { handler.onSending(applicationBuffer); }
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

		SSLEngineResult result = null;

		synchronized (bufferLock) {

			/* Actually wrapping... */
			applicationBuffer.flip();
			
			/*
			 * The engine has a single maximum for both directions (the one for receiving), so
			 * the size of the records sent is set by what is given to it.
			 */
			int end = applicationBuffer.limit();
			applicationBuffer.limit(Math.min(end, applicationBuffer.position() + maxRecordPayload));
			
			result = engine.wrap(applicationBuffer, rxOutbound.getBuffer());
			
			applicationBuffer.limit(end);

			/*
			 * if(!hasProducedBytes && result.bytesProduced() > 0) { hasProducedBytes =
			 * true; }
			 */

			applicationBuffer.compact();
		}
		
		if (isVerbose) {
			System.out.println("[SSL_Outbound] " + getName() + " :");
			System.out.println("\tunwrap result: " + result);
			System.out.println("\tnetwork buffer: " + rxOutbound.composeBufferInfo());
			System.out.println("\tapplication buffer: " + HeUtilities.printInfo(applicationBuffer));
			System.out.println("\n");
			LOG.record(DEBUG, StdSslOutbound.class, null, "SSL_Outbound",
				getName() + " :",
				"unwrap result: " + result,
				"network buffer: " + rxOutbound.composeBufferInfo(),
				"application buffer: " + HeUtilities.printInfo(applicationBuffer));
		}
		return result;

	}

	public int getBufferPosition() {
		return rxOutbound.getBufferPosition();
	}

	public int getApplicationBufferPosition() {
		synchronized (bufferLock) {
			return applicationBuffer.position();
		}
	}
	

	/**
	 * On the outbound side CLOSED should close quietly
	 */
	void onSslClosedNotified() {
		
		/* this is downwards propagating event since, WE initiate the close_notify */
		sslConnection.close();
	}



	public void onSslInterrupted(HeEvent event) {
		sslConnection.onSslInitiatedClosure(event);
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
	 * Synchronous to make code easier (stability > performance)
	 */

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

		HeByteBufferInfo networkBufferInfo = rxOutbound.getBufferInfo();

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

			rxOutbound.increaseNetworkBufferCapacity(nc);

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
			LOG.record(DEBUG, StdSslOutbound.class, null, "SSL_Outbound",
				"application buffer: " + HeUtilities.printInfo(applicationBuffer),
				"network buffer: " + rxOutbound.composeBufferInfo());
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
				extendedBuffer.put(applicationBuffer);

				/* replace (application buffer is in WRITE mode) */
				applicationBuffer = extendedBuffer;
			}
		}
	}



	@Override
	public ByteBuffer getBuffer() {
		// TODO Auto-generated method stub
		return null;
	}



	@Override
	public HeByteBufferInfo getBufferInfo() {
		// TODO Auto-generated method stub
		return null;
	}



	@Override
	public String composeBufferInfo() {
		// TODO Auto-generated method stub
		return null;
	}



	@Override
	public void increaseNetworkBufferCapacity(int nc) {
		// TODO Auto-generated method stub
		
	}



	@Override
	public void flush() {
		// TODO Auto-generated method stub
		
	}






	/* </utilities> */

}
