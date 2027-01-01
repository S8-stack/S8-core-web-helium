package com.s8.core.web.helium.rx.std;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;
import static com.s8.api.log.S8LogEntryNature.TRACE;
import static com.s8.api.log.S8LogEntryNature.WARNING;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConfiguration;
import com.s8.core.web.helium.rx.RxConnectionConfiguration;
import com.s8.core.web.helium.rx.RxEndpoint;


/**
 * reactive web server 
 * @author pc
 *
 */
public class StdRxServer implements RxEndpoint {


	public final static int INITIAL_POOL_SIZE = 1024;


	/**
	 * The loop wakes up at least at this period (in milliseconds) to close the
	 * connections which have timed out
	 */
	public final static long SELECT_TIMEOUT = 1000;


	/**
	 * Delay (in milliseconds) before accepting again after a failure. A failed
	 * accept (typically: no more file descriptors) leaves the key ready, so the loop
	 * would spin at full speed until some descriptor is released.
	 */
	public final static long ACCEPT_RETRY_DELAY = 1000;

	

	private final SiliconEngine ng;
	
	public final String name;

	private int port;

	private int backlog;

	/**
	 * server socket channel
	 */
	private ServerSocketChannel serverSocketChannel;

	Selector selector;

	final AtomicBoolean isRunning = new AtomicBoolean(false);

	AtomicBoolean isSelecting;


	public boolean rxIsVerbose;
	
	private RxConnectionConfiguration connectionConfig;

	final Object lock = new Object();


	private final Pool<StdRxConnection> connections = new Pool<>(n -> new StdRxConnection[n], INITIAL_POOL_SIZE);


	
	private int maxConnections;

	private int maxConnectionsPerAddress;

	/** number of connections in the pool (LOOP ONLY) */
	private int nConnections = 0;

	/** number of connections for each remote address, if limited (LOOP ONLY) */
	private final Map<InetAddress, Integer> nConnectionsByAddress = new HashMap<>();

	private SelectionKey acceptKey;

	private boolean isAcceptSuspended = false;

	private long acceptResumeTime;


	private HeEndpointHandler handler;

	public StdRxServer(SiliconEngine ng, HeWebConfiguration configuration) {
		super();

		this.ng = ng;
		
		// setup
		this.name = configuration.name;
		this.port = configuration.port;

		
		initialize(configuration.rxLayer);
	}

	
	
	/**
	 * Perform initializing
	 * @param config
	 */
	private void initialize(RxConfiguration config) {
		
		backlog = config.backlog;
		rxIsVerbose = config.isVerbose;
		maxConnections = config.maxConnections;
		maxConnectionsPerAddress = config.maxConnectionsPerAddress;
		
		/* derive connection configuration */
		RxConnectionConfiguration connnectionConfig = new RxConnectionConfiguration();
		connnectionConfig.socketConfiguration = config.socketConfiguration;
		connnectionConfig.initialNetworkBufferCapacity = config.networkBufferInitialCapacity;
		connnectionConfig.writeTimeout = config.writeTimeout;
		connnectionConfig.isVerbose = rxIsVerbose;
		connectionConfig = connnectionConfig;
	}
	
	
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	/**
	 * Up-casting definition method
	 * @return
	 */
	/*
	@Override
	public abstract RxWebConfiguration getConfiguration();
	 */

	




	@Override
	public void start() throws Exception {

		//app.startProcessingUnits(); --> MUST now be external

		startRxLayer();
	}

	/**
	 * Start web server in a thread
	 * 
	 * @throws IOException
	 * @throws Exception 
	 */
	public void startRxLayer() throws Exception {

		

		isSelecting = new AtomicBoolean(false);



		// open selector
		selector = Selector.open();

		// create new server socket
		serverSocketChannel = ServerSocketChannel.open();

		// bind it to its address and port
		serverSocketChannel.bind(new InetSocketAddress(port), backlog);

		// activate non-blocking mode
		serverSocketChannel.configureBlocking(false);

		// register socket channel for integrating for accepting new connection with selector
		acceptKey = serverSocketChannel.register(selector, SelectionKey.OP_ACCEPT);

		// start the system
		isRunning.set(true);
		
		ng.pushWatchTask(new SelectKeysTask(this));
	}

	



	/**
	 * 
	 */
	void serve() {

		try {

			if(rxIsVerbose) {
				System.out.println("\t->server loop++ (Selecting new keys)");	
				LOG.record(TRACE, StdRxServer.class, null, "StdRxServer", "server loop++ (Selecting new keys)");
			}

			// update observables
			connections.traverse(connection -> update(connection));

			if(isAcceptSuspended && System.nanoTime() - acceptResumeTime > 0) {
				isAcceptSuspended = false;
				acceptKey.interestOps(SelectionKey.OP_ACCEPT);
			}

			// select the right channels
			selector.select(SELECT_TIMEOUT);

			/*
			extract the selected key set
			 */
			Set<SelectionKey> selectedKeys = selector.selectedKeys();

			Iterator<SelectionKey> iterator = selectedKeys.iterator();

			while (iterator.hasNext()) {

				SelectionKey key = iterator.next();

				/*
				 * Remove this key from selection set. Because the Selector never does that, it
				 * only adds to the set, so if you don't do it you will reprocess the event
				 * yourself next time the Selector returns.
				 * 
				 * I just recently learned that my foreach loop over the selected keys set is
				 * bad. foreach uses the set's iterator. Modifying a collection directly (not
				 * via the iterator's methods) while iterating over it may result in
				 * "arbitrary, undeterministic" behavior.
				 * 
				 * The selected keys set may provide a fail-fast iterator. Fail-fast iterators
				 * detect such modifications and throw a ConcurrentModificationException upon
				 * the next iteration. So modifying the set in a foreach either risks
				 * undeterministic behavior or may cause exceptions - depending on the iterator
				 * implementation.
				 * 
				 * Solution: don't use foreach. Use the iterator and remove the key via
				 * iterator.remove().
				 * 
				 * Done FIRST, so that a failure while processing the key cannot leave it in the
				 * set.
				 */
				iterator.remove();

				// filter OP_ACCEPT
				if(key.isValid()) {
					if (key.isAcceptable()) {

						acceptConnection();
					}
					/*
					 *  perform other types of operations
					 *  (the connection has already been created)
					 */
					else { 
						((StdRxConnection) key.attachment()).process();
					}
				}


				/* </connection-IO> */
			}
		}
		catch (IOException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxServer.class, null, "StdRxServer", "Selection loop failure", LOG.format(e));
		}
		catch (Throwable e) {
			/*
			 * Last line of defense: this method is called by the task hosting the loop, and
			 * nobody restarts the loop if it throws.
			 */
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxServer.class, null, "StdRxServer", "Unexpected selection loop failure", StdRxConnection.format(e));
		}
	}


	/**
	 * @return true if the connection has to be removed from the pool
	 */
	private boolean update(StdRxConnection connection) {
		boolean isRemoved;
		try {
			isRemoved = connection.update();
		}
		catch (Throwable e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxServer.class, null, "StdRxServer", "Failed to update connection, now closing it", StdRxConnection.format(e));
			connection.onRxInitiatedClosure(HeEvent.RX_HANDLER_FAILED);
			isRemoved = true;
		}
		if(isRemoved) {
			nConnections--;
			if(connection.remoteAddress != null) {
				nConnectionsByAddress.computeIfPresent(connection.remoteAddress, (address, n) -> n > 1 ? n - 1 : null);
			}
		}
		return isRemoved;
	}


	/**
	 * @return true if one more connection from this address is within the limits
	 */
	private boolean isAcceptable(InetAddress remoteAddress) {
		if(maxConnections > 0 && nConnections >= maxConnections) { return false; }
		return maxConnectionsPerAddress <= 0 
				|| nConnectionsByAddress.getOrDefault(remoteAddress, 0) < maxConnectionsPerAddress;
	}


	private void acceptConnection() {

		SocketChannel socketChannel = null;
		try {
			/* accept triggers creation of socket channel */
			socketChannel = serverSocketChannel.accept();
		}
		catch (IOException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxServer.class, null, "StdRxServer", "Failed to accept connection", LOG.format(e));
			acceptKey.interestOps(0);
			acceptResumeTime = System.nanoTime() + ACCEPT_RETRY_DELAY * 1000000L;
			isAcceptSuspended = true;
		}

		/* null if the peer is already gone */
		if(socketChannel == null) { return; }

		boolean isAccepted = false;
		try {
			InetAddress remoteAddress = socketChannel.socket().getInetAddress();

			if(isAcceptable(remoteAddress)) {

				/* setup channel as NON-BLOCKING (always) */
				socketChannel.configureBlocking(false);

				// no selection so far, but build key
				SelectionKey selectionKey = socketChannel.register(selector, 0);

				/* create connection */
				StdRxConnection connection = createConnection(socketChannel, selectionKey);

				/* attach this connection to the key */
				selectionKey.attach(connection);

				/* add connection to the pool */
				connections.add(connection);
				isAccepted = true;
				nConnections++;
				if(maxConnectionsPerAddress > 0) {
					connection.remoteAddress = remoteAddress;
					nConnectionsByAddress.merge(remoteAddress, 1, Integer::sum);
				}

				/* trigger connection reception */
				connection.receive();
			}
			else if(rxIsVerbose) {
				System.out.println("[StdRxServer] connection refused: too many connections");
				LOG.record(WARNING, StdRxServer.class, null, "StdRxServer", "connection refused: too many connections");
			}
		}
		catch (Throwable e) {
			/* upper layers create their handlers here: see StdRxConnection.process() */
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxServer.class, null, "StdRxServer", "Failed to set up connection", StdRxConnection.format(e));
		}
		finally {
			/* closing the channel also cancels its key */
			if(!isAccepted) {
				try { socketChannel.close(); }
				catch (IOException e) { /* nothing more to do */ }
			}
		}
	}


	private StdRxConnection createConnection(SocketChannel socketChannel, SelectionKey selectionKey) throws IOException {
		StdRxConnection connection = new StdRxConnection(this, name, socketChannel, connectionConfig);
		connection.setSelectionKey(selectionKey);
		try {
			connection.bind(handler.createConnectionHandler(connection));
		} 
		catch (HeException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxServer.class, null, "StdRxServer", "Failed to create connection", LOG.format(e));
			throw new IOException("Failed to create connection: "+e.getMessage());
		}
		connection.initialize();
		return connection;
	}

	
	private final Object socketClosingEventLock = new Object();
	
	private SiEventListener socketClosing;
	
	
	
	void close() {
		

		connections.traverse(connection -> {
			connection.onRxInitiatedClosure(HeEvent.RX_ENDPOINT_SHUT_DOWN);
			return false;
		});
		
		try {
			serverSocketChannel.close();
		} 
		catch (IOException e) {
			e.printStackTrace();
			LOG.record(WARNING, StdRxServer.class, null, "StdRxServer", "Failed to close server socket channel", LOG.format(e));
		}
		synchronized (socketClosingEventLock) { 
			if(socketClosing != null) { socketClosing.onHappened(); }
		}
		
		
	}
	

	@Override
	public void stop(SiEventListener onStopped) throws Exception {
		
		synchronized (socketClosingEventLock) { this.socketClosing = onStopped;	}
		
		isRunning.set(false);
		selector.wakeup();
		
		//getApp().stopProcessingUnits(); --> MUST now be external
	}


	@Override
	public void keySelectorWakeup() {
		selector.wakeup();
	}



	@Override
	public String getName() {
		return name;
	}
	
	
	

}
