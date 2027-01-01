package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.channels.CancelledKeyException;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.rx.RxConnectionConfiguration;
import com.s8.core.web.helium.rx.RxEndpoint;
import com.s8.core.web.helium.rx.RxSocketConfiguration;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.WARNING;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

/**
 * 
 * Important notice
 * 
 * The rule is: only the selector thread touches the SelectionKey and the
 * SocketChannel. close() is called from anywhere else: a Silicon engine thread
 * inside onReceived, the HTTP/2 layer sending GOAWAY, Tungsten's watchdog, the
 * agent on SHUTDOWN. If close() closed the channel directly from that thread,
 * three things go wrong:
 * 
 * Cancelled key during the loop's own work. Closing a channel cancels its key.
 * If the selector thread is at that moment inside process() for that
 * connection, its next isReadable() / isWritable() / interestOps() call throws
 * CancelledKeyException. That is unchecked, serve() catches only IOException,
 * and the loop dies. This is the exact crash you just nailed, in its
 * cross-thread form. The in-thread form was inbound.read() closing while
 * process() still had isWritable() to run, which you fixed by returning an
 * HeEvent and closing after all ops. Concurrent I/O on the channel. The loop
 * may be in socketChannel.read() or write() while the other thread closes it.
 * You get AsynchronousCloseException on the loop thread, again reported as an
 * error rather than a clean closure. Pool consistency. Removing the connection
 * from the Pool is not thread safe (its javadoc says so). Only the loop may
 * null the slot, and it does that from update() when it sees CLOSING or CLOSED.
 * 
 * So close() publishes an intent, state = CLOSING (volatile, so visible), and
 * wakeup() makes the loop act on it right away. The loop then runs update() at
 * the top of the next iteration, finds CLOSING, and calls rxClose() at a point
 * where it is not in the middle of any key or channel operation. Same reason
 * receive() and send() set a need flag and wake up instead of calling
 * interestOps() themselves: interestOps() from a foreign thread blocks until
 * the selector returns from select() on some JDKs, and races with the loop's
 * own cache observerFilter.
 * 
 * The one exception is rxClose() called from runOperations()'s case CLOSING and
 * from onRxInterrupted(): both run on the loop thread, after all ops of that
 * pass, so they respect the rule.
 * 
 * @author pc
 *
 */
public class StdRxConnection implements HeConnection {



	public final RxEndpoint endpoint;


	/**
	 * the encapsulated channel
	 */
	private final SocketChannel socketChannel;


	/**
	 * selection key
	 */
	private SelectionKey selectionKey;


	/**
	 * lock for needs
	 */
	private final Object needLock = new Object();


	private int need = 0;


	/**
	 * the key interests operations cache.
	 */
	int observerFilter;


	/**
	 * the current state of connection
	 */
	volatile State state;


	// private AtomicBoolean isConnectingRequested;

	/**
	 * request closing at the next update
	 */
	// private AtomicBoolean isClosingRequested;

	/**
	 * Rx layer verbosity
	 */
	private boolean rxIsLayerVerbose;

	private RxConnectionConfiguration config;

	final StandardRxInbound inbound;

	final StandardRxOutbound outbound;


	/**
	 * Handler for this connection
	 */
	HeConnectionHandler handler;


	/**
	 * Time (see {@link System#nanoTime()}) at which this connection is closed,
	 * meaningful only if the matching flag is set
	 */
	private volatile long deadline;

	private volatile boolean isDeadlineArmed = false;

	/** same for pending output that the peer does not read (LOOP ONLY) */
	private long writeDeadline;

	private boolean isWriteDeadlineArmed = false;


	/**
	 * address of the peer, as counted by the server (see {@link StdRxServer})
	 */
	InetAddress remoteAddress;
	

	/**
	 * 
	 * @param id
	 * @param socketChannel
	 * @throws IOException 
	 */
	public StdRxConnection(RxEndpoint endpoint, String name, SocketChannel socketChannel, RxConnectionConfiguration config) throws IOException {
		super();

		this.endpoint = endpoint;

		this.socketChannel = socketChannel;

		this.config = config.clone();

		addNeed(Need.RECEIVE);

		boolean isVerbose = config.isVerbose;


		/* create inbound and link it with its handler */
		inbound = new StandardRxInbound(this, name, isVerbose);


		/* create outbound and link it with its handler */
		outbound = new StandardRxOutbound(this, name, isVerbose);

	}


	/**
	 * 
	 * @param selectionKey
	 */
	public void setSelectionKey(SelectionKey selectionKey) {
		this.selectionKey = selectionKey;
	}

	public boolean isRegistered() {
		return selectionKey != null;
	}


	public void bind(HeConnectionHandler handler) {
		inbound.bind(handler.getInboundHandler());
		outbound.bind(handler.getOutboundHandler());
		this.handler = handler;
	}


	public void initialize() throws IOException {

		/** Initialize controller first to allow settings override */
		handler.initialize();


		rxInitialize();

		/* initialize inbound */
		inbound.initialize();


		/* initialize outbound */
		outbound.initialize();

	}



	/**
	 * Must be called right after connection creation
	 * 
	 * @throws IOException
	 */
	private void rxInitialize() throws IOException {

		this.rxIsLayerVerbose = config.isVerbose;
		if (rxIsLayerVerbose) {
			System.out.println("[RxWebEnpoint] endpoint has just been created");
			LOG.record(DEBUG, StdRxConnection.class, null, "RxWebEnpoint", "endpoint has just been created");
		}

		// configure socket
		RxSocketConfiguration socketConfiguration = config.socketConfiguration;
		if (socketConfiguration != null) {
			socketConfiguration.setup(socketChannel.socket(), rxIsLayerVerbose);
		}

		if (rxIsLayerVerbose) {
			RxSocketConfiguration.read(socketChannel.socket());
		}

		state = socketChannel.isConnected() ? State.CONNECTED : State.NOT_INITIATED;		
	}




	/**
	 * connect
	 */
	public void connect() {

		// update status
		state = State.WAITING_FOR_CONNECTION_COMPLETION;

		// notify selector
		endpoint.keySelectorWakeup();

	}


	/**
	 * @throws IOException 
	 */
	@Override
	public void receive() {

		/* <DEBUG> 

		System.out.println(">>Receive asked (previously: "+need+")");
		if(need==Need.SHUT_DOWN) {
			throw new RuntimeException("Cannot ask for sending once shut down has been requested");
		}
		</DEBUG> */

		// update flag
		addNeed(Need.RECEIVE);

		// notify selector
		endpoint.keySelectorWakeup();
	}


	@Override
	public void send() {
		/* <DEBUG> 
		System.out.println(">>Send asked (previously: "+need+")");
		if(need==Need.SHUT_DOWN) {
			throw new RuntimeException("Cannot ask for sending once shut down has been requested");
		}
	 	</DEBUG> */

		// update flag
		addNeed(Need.SEND);

		// notify selector
		endpoint.keySelectorWakeup();

	}

	//public abstract void close();

	public void addNeed(int code) {
		synchronized (needLock) { need |= code; }
	}

	public void clearNeed(int code) {
		synchronized (needLock) { need &= ~code; }
	}

	public boolean hasNeed(int code) {
		synchronized (needLock) { return (need & code) == code; }
	}

	public boolean consumeNeed(int code) {
		synchronized (needLock) { boolean t = (need & code) == code; need &= ~code; return t; }
	}

	/**
	 * The underlying socket channel
	 * 
	 * @return
	 */
	public SocketChannel getSocketChannel() {
		return socketChannel;
	}

	public void wakeup() {
		endpoint.keySelectorWakeup();
	}


	/* <connection-processing> */

	/**
	 * 
	 * Update:
	 * <ul>
	 * <li>Operations of interest for this connection, from a selector point of view</li>
	 * <li>State</li>
	 * </ul>
	 * 
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * MUST only be called by the endpoint
	 * Update interest set
	 * 
	 * @return true if the connection has to be deleted, false otherwise
	 */
	boolean update() {

		if(state == State.CONNECTED && isTimedOut()) {
			onRxInitiatedClosure(HeEvent.RX_TIMED_OUT);
			return true; /* remove this connection from the pool */
		}

		if(selectionKey != null) { /* is registered */
			if(socketChannel.isOpen()) {

				int ops = 0;
				if(state == State.WAITING_FOR_CONNECTION_COMPLETION) {

					/* <update-observed> */
					ops |= SelectionKey.OP_CONNECT;
					/* isRemoved = false; (already set as false) */
				}
				else if(state == State.CONNECTED) {
					

					if(hasNeed(Need.RECEIVE)) { ops |= SelectionKey.OP_READ; }

					if(hasNeed(Need.SEND)) { ops |= SelectionKey.OP_WRITE; }

					/* isRemoved = false; (already set as false) */
				}
				else if(state == State.CLOSING){
					rxDispose();
					return true; /* remove this connection from the pool */
				}
				else if(state == State.CLOSED ){
					return true; /* remove this connection from the pool */
				}
				/*  NOT_INITIATED */
				else {
					/* isRemoved = false; (already set as false) */	
				}

				// if filter has been updated
				if (selectionKey.isValid() && ops != observerFilter) {

					// update cache
					observerFilter = ops;

					// update key
					selectionKey.interestOps(observerFilter);
					
				}
				/* </update-observed> */

			}
			else {

				/*
				 * No reason to observe anything else now
				 */
				if (selectionKey.isValid()) {
					selectionKey.interestOps(0);
				}
				
				/*
				 * Initiate closing sequence
				 */
				rxDispose();
				return true;
			}
		}
		
		/* keep this connection in the pool */
		return false;
	}


	/**
	 * connection process the I/O
	 */
	void process() {
		
		if(selectionKey != null) {

			HeEvent event;
			try {
				event = runOperations();
			}
			catch (Throwable exception) {
				/*
				 * Whatever happens while processing the bytes of ONE peer must not go up to the
				 * selection loop: it would stop the whole server.
				 */
				exception.printStackTrace();
				LOG.record(EXCEPTION, StdRxConnection.class, null, "RxConnection", "Failed to process connection, now closing it", format(exception));
				event = HeEvent.RX_HANDLER_FAILED;
			}
			if(event != HeEvent.NONE) {
				onRxInitiatedClosure(event);
			}
		}
	}

		
	private HeEvent runOperations() {
		// Duplicate security line
		if(selectionKey.isValid()) {
			
			switch(state) {

			case NOT_INITIATED : // idle, do nothing
				break;

			case WAITING_FOR_CONNECTION_COMPLETION :


				// filter OP_CONNECT
				if (selectionKey.isConnectable() && socketChannel.isConnectionPending()) {

					// try to finish connection
					boolean isNowConnected = false;
					try {
						isNowConnected = socketChannel.finishConnect();
					}
					catch (IOException exception) {

						// try to re-launch, so don't stop
						//
						if(rxIsLayerVerbose) {
							System.out.println("[RxConnection]: connection push has encountered an error: "+exception.getMessage());
							System.out.println("[RxConnection]: SKIPPED and continued");	
							LOG.record(EXCEPTION, StdRxConnection.class, null, "RxConnection", "connection push has encountered an error: "+exception.getMessage(), "SKIPPED and continued");
						}

						// close connection
						return HeEvent.RX_CONNECT_FAILED;
					}

					// stop requesting connection if now connected, continue otherwise
					if(isNowConnected) { state = State.CONNECTED; }
				}
				break;

			case CONNECTED :

				// filter OP_READ
				if (selectionKey.isReadable()) { 
					HeEvent result = inbound.read();
					if(result != HeEvent.NONE) { return result; }
				}

				// filter OP_WRITE
				if (selectionKey.isWritable()) { 
					HeEvent result = outbound.write();
					if(result != HeEvent.NONE) { return result; }
				}

				break;

			case CLOSING: rxDispose();
			break;

			case CLOSED:
				// idle, nothing to do
				break;
			}
		}
		return HeEvent.NONE;
	}

	
	
	
	/**
	 * To be called exclusively from within inbound.read, outbound.write (for thread safety reason)
	 */
	void onRxInitiatedClosure(HeEvent event) {
		rxDispose();
		try {
			handler.onClosed(event);
		}
		catch (Throwable exception) {
			/* same reason as in process(): the loop must survive */
			exception.printStackTrace();
			LOG.record(WARNING, StdRxConnection.class, null, "RxConnection", "Closing handler failed", format(exception));
		}
	}


	static String format(Throwable throwable) {
		return throwable instanceof Error ? LOG.format((Error) throwable) : LOG.format((Exception) throwable);
	}


	/* <timeouts> */

	@Override
	public void armTimeout(long delay) {
		if(delay > 0) {
			deadline = System.nanoTime() + delay * 1000000L;
			isDeadlineArmed = true;
		}
		else {
			isDeadlineArmed = false;
		}
	}


	@Override
	public void disarmTimeout() {
		isDeadlineArmed = false;
	}


	/**
	 * LOOP ONLY
	 * 
	 * @param nBytes     number of bytes that the peer has just taken
	 * @param isPending  true if some bytes are left
	 */
	void onWritten(int nBytes, boolean isPending) {
		if(!isPending) {
			isWriteDeadlineArmed = false;
		}
		else if(config.writeTimeout > 0 && (nBytes > 0 || !isWriteDeadlineArmed)) {
			writeDeadline = System.nanoTime() + config.writeTimeout * 1000000L;
			isWriteDeadlineArmed = true;
		}
	}


	private boolean isTimedOut() {
		if(!isDeadlineArmed && !isWriteDeadlineArmed) { return false; }
		long now = System.nanoTime();
		return (isDeadlineArmed && now - deadline > 0) || (isWriteDeadlineArmed && now - writeDeadline > 0);
	}

	/* </timeouts> */
	
	
	/**
	 * 
	 * Close the socket, cancel the key (if registered), mark {@code CLOSED} and
	 * drop the connection from the pool. <b>LOOP ONLY</b>.
	 *
	 * @param connection the connection to finalize
	 */
	private void rxDispose() {
		// close underlying channel
		try {
			socketChannel.close();	
		}
		catch (IOException exception) {
			exception.printStackTrace();
			LOG.record(WARNING, StdRxConnection.class, null, "RxConnection", "Failed to close socket channel", LOG.format(exception));
		}

		// Requests that the registration of this key's channel with its selector be cancelled.
		if(selectionKey != null) {
			try {
				selectionKey.cancel();
			}
			catch (CancelledKeyException exception) {
				exception.printStackTrace();
				LOG.record(WARNING, StdRxConnection.class, null, "RxConnection", "Failed to cancel selection key", LOG.format(exception));
			}	
		}
		state = State.CLOSED;
	}
	
	
	
	/**
	 * see rule of the rx connection to get why not closed direclty
	 */
	@Override
	public void close() {
		state = State.CLOSING;
		endpoint.keySelectorWakeup();
	}
	


	@Override
	public HeInbound getInbound() {
		return inbound;
	}


	@Override
	public HeOutbound getOutbound() {
		return outbound;
	}





	/* </connection-processing> */



}
