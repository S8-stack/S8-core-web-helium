package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.nio.channels.CancelledKeyException;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.rx.RxConnectionConfiguration;
import com.s8.core.web.helium.rx.RxEndpoint;
import com.s8.core.web.helium.rx.RxSocketConfiguration;

/**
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
	State state;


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

		if(isRegistered()) {

			// update status
			state = State.WAITING_FOR_CONNECTION_COMPLETION;

			// notify selector
			endpoint.keySelectorWakeup();
		}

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

		if(isRegistered()) {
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
					rxClose();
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
				rxClose();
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
		
		if(isRegistered()) {

			try {
				// Duplicate security line
				if(selectionKey.isValid()) {
					
					switch(state) {

					case NOT_INITIATED : // idle, do nothing
						break;

					case WAITING_FOR_CONNECTION_COMPLETION :


						// filter OP_CONNECT
						if (selectionKey.isConnectable() && socketChannel.isConnectionPending()) {

							// try to finish connection
							boolean isNowConnected = socketChannel.finishConnect();

							// stop requesting connection if now connected, continue otherwise
							if(isNowConnected) { state = State.CONNECTED; }
						}
						break;

					case CONNECTED :

						// filter OP_READ
						if (selectionKey.isReadable()) { inbound.read(); }

						// filter OP_WRITE
						if (selectionKey.isWritable()) { outbound.write(); }

						break;

					case CLOSING: rxClose();
					break;

					case CLOSED:
						// idle, nothing to do
						break;
					}
				}
			}
			catch (IOException exception) {

				// try to re-launch, so don't stop
				//
				if(rxIsLayerVerbose) {
					System.out.println("[RxConnection]: connection push has encountered an error: "+exception.getMessage());
					System.out.println("[RxConnection]: SKIPPED and continued");	
				}

				// close connection
				onRxFailed(exception);
			}

		}
	}


	
	/**
	 * To be called exclusively from within inbound.read, outbound.write (for thread safety reason)
	 */
	void onRxRemotelyClosed() {
		rxClose();
		handler.onRemotelyClosed();
	}


	void onRxFailed(IOException exception) {
		rxClose();
		handler.onFailed(exception);
	}
	
	
	/**
	 * Close the socket, cancel the key (if registered), mark {@code CLOSED} and
	 * drop the connection from the pool. <b>LOOP ONLY</b>.
	 *
	 * @param connection the connection to finalize
	 */
	private void rxClose() {
		// close underlying channel
		try {
			socketChannel.close();	
		}
		catch (IOException exception) {
			exception.printStackTrace();
		}

		// Requests that the registration of this key's channel with its selector be cancelled.
		try {
			selectionKey.cancel();
		}
		catch (CancelledKeyException exception) {
			exception.printStackTrace();
		}
		state = State.CLOSED;
	}
	
	
	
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
