package com.s8.core.web.helium.rx.std;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;
import static com.s8.api.log.S8LogEntryNature.INFO;
import static com.s8.api.log.S8LogEntryNature.TRACE;
import static com.s8.api.log.S8LogEntryNature.WARNING;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.arch.silicon.watch.WatchSiTask;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConfiguration;
import com.s8.core.web.helium.rx.RxConnectionConfiguration;
import com.s8.core.web.helium.rx.RxEndpoint;


/**
 * <h1>StdRxClient</h1>
 * <p>
 * Reactive (NIO, non-blocking) multi-connection TCP client, counterpart of
 * {@link StdRxServer}: one selector, one selection loop hosted by the
 * {@link SiliconEngine} as a {@link WatchSiTask}, and a pool of
 * {@link StdRxConnection} driven by that loop. The client never creates a
 * thread of its own.
 * </p>
 *
 * <h2>Selector ownership</h2>
 * <p>
 * The selector is touched by the loop only (plus {@code wakeup()}, which is
 * thread-safe and the only selector call other threads make). Opening a
 * connection ({@link #connect(String, int, HeEndpointHandler)}) does not
 * register anything: it creates the {@link StdRxConnection} in the
 * <i>unregistered</i> state (no selection key yet), binds and initializes it,
 * pushes it to the concurrent pool and wakes the selector up. At every
 * iteration the loop traverses the pool and, for each connection, registers it
 * if it is not yet registered, finalizes it if it is closing, or refreshes its
 * interest ops; then it selects and dispatches ready ops. The loop stalling in
 * {@code select()} while the network is quiet is the normal state.
 * </p>
 *
 * <h2>Lifecycle of a connection</h2>
 * <ol>
 * <li>{@link #connect}: channel opened in non-blocking mode, TCP connect
 * initiated (never blocks), connection created unregistered, connection handler
 * created by the endpoint handler and bound, {@code initialize()} cascaded to
 * the upper layers, connection pushed to the pool, selector woken up. Upper
 * layers may already request {@code send()} / {@code receive()}: the needs are
 * recorded and honoured once registered.</li>
 * <li>Loop, next iteration: channel registered with interest ops 0, key handed
 * to the connection, state moved from {@code NOT_INITIATED} to
 * {@code WAITING_FOR_CONNECTION_COMPLETION} (connect pending, OP_CONNECT
 * observed) or {@code CONNECTED} (connect already completed).</li>
 * <li>Loop: interest ops follow the connection's needs; ready ops are dispatched
 * to the connection ({@code finishConnect}, read, write).</li>
 * <li>{@code close()} from any layer flags {@code CLOSING}; the loop closes the
 * socket, cancels the key, marks {@code CLOSED} and drops the connection from
 * the pool. The shared connection only does this itself when a ready op shows
 * up in {@code CLOSING} state, which never happens since its interest ops are
 * then empty.</li>
 * </ol>
 *
 * <h2>Legacy single-connection mode</h2>
 * <p>
 * {@link #start()} opens a <i>primary</i> connection towards
 * {@code configuration.host} and {@code configuration.port} with the handler
 * given to {@link #bindHandler(HeEndpointHandler)}; {@link #send()},
 * {@link #receive()} and {@link #connect()} address that primary connection.
 * Further connections are opened with {@link #connect(String, int, HeEndpointHandler)}.
 * </p>
 *
 * <h2>Threading</h2>
 * <p>
 * I/O callbacks run on the engine's watch thread ("ENDPOINT OPERATED"). The
 * pool is a {@link CopyOnWriteArrayList}: appended by any thread, traversed and
 * pruned by the loop over a consistent snapshot. {@link #stop(Event)} flips the
 * running flag and wakes the selector; the loop's last run finalizes every
 * connection, closes the selector and fires the event.
 * </p>
 *
 * @author pc
 */
public class StdRxClient implements HeClient, RxEndpoint {


	private final SiliconEngine ng;

	private final String name;

	/**
	 * host of the legacy primary connection
	 */
	public final String host;

	/**
	 * port of the legacy primary connection
	 */
	private final int port;

	private RxConnectionConfiguration connectionConfig;

	private boolean isVerbose;

	/**
	 * Loop-owned selector (other threads only call {@code wakeup()}).
	 */
	private final Selector selector;

	/**
	 * Unregistered, live and closing connections.
	 */
	private final List<StdRxConnection> pool = new CopyOnWriteArrayList<>();

	/**
	 * read by the loop task, written by {@link #startRxLayer()} and {@link #stop(Event)}
	 */
	final AtomicBoolean isRunning = new AtomicBoolean(false);

	/**
	 * legacy primary connection handler and connection
	 */
	private HeEndpointHandler handler;

	private volatile StdRxConnection primaryConnection;

	/**
	 * {@code true}: {@link #start()} opens the legacy primary connection towards
	 * the configured host and port; {@code false}: connections are only opened
	 * through {@link #connect(String, int, HeEndpointHandler)} (multi-connection
	 * usage by the SSL / plain / HTTP/2 client layers)
	 */
	private final boolean isAutoConnecting;

	/**
	 * event fired once the loop has stopped (written by {@link #stop(Event)},
	 * read by the loop after it observed {@code isRunning == false})
	 */
	private volatile SiEventListener stopping;


	/**
	 * Legacy constructor: {@link #start()} opens the primary connection.
	 *
	 * @param ng            the engine whose watch unit hosts the selection loop
	 * @param configuration the web configuration (name, host, port, rx layer)
	 * @throws IOException if the selector cannot be opened
	 */
	public StdRxClient(SiliconEngine ng, HeWebConfiguration configuration) throws IOException {
		this(ng, configuration, true);
	}


	/**
	 * @param ng               the engine whose watch unit hosts the selection loop
	 * @param configuration    the web configuration (name, host, port, rx layer)
	 * @param isAutoConnecting whether {@link #start()} opens the legacy primary
	 *                         connection (see {@link #isAutoConnecting})
	 * @throws IOException if the selector cannot be opened
	 */
	public StdRxClient(SiliconEngine ng, HeWebConfiguration configuration, boolean isAutoConnecting) throws IOException {
		super();
		this.ng = ng;
		this.isAutoConnecting = isAutoConnecting;
		this.name = configuration.name;
		this.host = configuration.host;
		this.port = configuration.port;
		initialize(configuration.rxLayer);

		/* opened upfront so that connect() may be called before start() */
		this.selector = Selector.open();
	}


	@Override
	public String getName() {
		return name;
	}


	/**
	 * Derive the per-connection configuration from the layer configuration.
	 *
	 * @param props the rx layer configuration
	 */
	private void initialize(RxConfiguration props) {
		RxConnectionConfiguration config = new RxConnectionConfiguration();
		config.socketConfiguration = props.socketConfiguration;
		config.initialNetworkBufferCapacity = props.networkBufferInitialCapacity;
		config.isVerbose = props.isVerbose;
		connectionConfig = config;
		isVerbose = props.isVerbose;
	}


	/**
	 * Declare the handler of the legacy primary connection opened by {@link #start()}.
	 */
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	@Override
	public void start() throws Exception {
		startRxLayer();
	}


	/**
	 * Push the loop task to the engine and, in auto-connect mode, open the
	 * legacy primary connection.
	 *
	 * @throws IOException if the primary connection cannot be initiated
	 * @throws HeException if no handler is bound or the handler cannot be created
	 */
	public void startRxLayer() throws IOException, HeException {
		if(isAutoConnecting && handler == null) {
			throw new HeException("[StdRxClient] No handler bound for the primary connection");
		}
		isRunning.set(true);
		ng.pushWatchTask(new LoopTask());
		if(isAutoConnecting) {
			primaryConnection = connect(host, port, handler);
		}
	}


	/**
	 * <p>
	 * Open a connection. Performed on the caller thread, except the selector
	 * registration which is left to the loop:
	 * </p>
	 * <ol>
	 * <li>non-blocking {@link SocketChannel} opened, TCP connect initiated;</li>
	 * <li>unregistered {@link StdRxConnection} wrapping the channel; the
	 * connection handler is created by the endpoint handler and bound;
	 * {@code initialize()} cascades to the upper layers;</li>
	 * <li>connection pushed to the pool, selector woken up.</li>
	 * </ol>
	 *
	 * @param host    target host
	 * @param port    target port
	 * @param factory factory of the connection handler of the layer above
	 * @return the Rx connection (upper layers wrap it)
	 * @throws IOException if the socket cannot be opened or initialized
	 * @throws HeException if the upper layer fails to create its handler
	 */
	public StdRxConnection connect(String host, int port, HeEndpointHandler factory) throws IOException, HeException {

		SocketChannel socketChannel = SocketChannel.open();
		socketChannel.configureBlocking(false);
		socketChannel.connect(new InetSocketAddress(host, port));

		StdRxConnection connection = new StdRxConnection(this, name, socketChannel, connectionConfig);
		try {
			HeConnectionHandler connectionHandler = factory.createConnectionHandler(connection);
			connection.bind(connectionHandler);
			connection.initialize();
		}
		catch (IOException | HeException e) {
			socketChannel.close();
			throw e;
		}

		pool.add(connection);
		selector.wakeup();

		if(isVerbose) {
			System.out.println("[StdRxClient] connection initiated towards " + host + ":" + port);
			LOG.record(INFO, StdRxClient.class, null, "StdRxClient", "connection initiated towards " + host + ":" + port);
		}
		return connection;
	}


	/**
	 * Watch task hosting the loop: one iteration per run, rescheduled while
	 * running; the last run finalizes the stop.
	 */
	private class LoopTask implements WatchSiTask {

		@Override
		public String describe() {
			return "(Rx) CLIENT_SELECT_KEYS";
		}

		@Override
		public WatchSiTask run() {
			if(isRunning.get()) {
				select();
				return this;
			}
			else {
				close();
				return null;
			}
		}
	}


	/**
	 * <p>
	 * One iteration of the selection loop. <b>LOOP ONLY</b>.
	 * </p>
	 * <ol>
	 * <li>traverse the pool: finalize closing connections, register unregistered
	 * ones, refresh interest ops of the others;</li>
	 * <li>select (blocks until a network event or a {@code wakeup()});</li>
	 * <li>dispatch ready ops.</li>
	 * </ol>
	 * <p>
	 * {@link #connect} wakes the selector right after pushing a connection, so an
	 * unregistered connection is picked up by step 1 of the very next iteration
	 * (a wakeup issued outside {@code select()} makes the next {@code select()}
	 * return immediately).
	 * </p>
	 */
	void select() {
		try {
			if(isVerbose) {
				System.out.println("\t->client loop++ (Selecting new keys)");
				LOG.record(TRACE, StdRxClient.class, null, "StdRxClient", "client loop++ (Selecting new keys)");
			}

			for(StdRxConnection connection : pool) {
				if(connection.state == State.CLOSING || !connection.getSocketChannel().isOpen()) {
					finalize(connection);
				}
				else if(!connection.isRegistered()) {
					register(connection);
				}
				else {
					connection.update();
				}
			}

			selector.select();

			Set<SelectionKey> selectedKeys = selector.selectedKeys();
			Iterator<SelectionKey> iterator = selectedKeys.iterator();
			while(iterator.hasNext()) {
				SelectionKey key = iterator.next();
				iterator.remove();
				if(key.isValid()) {
					((StdRxConnection) key.attachment()).process();
				}
			}
		}
		catch (Exception e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdRxClient.class, null, "StdRxClient", "Selection loop failure", LOG.format(e));
		}
	}


	/**
	 * <p>
	 * Register an unregistered connection. <b>LOOP ONLY</b>. The channel is
	 * registered with interest ops 0 (the connection computes them from its
	 * needs), the key is attached to the connection and handed to it, and the
	 * state leaves {@code NOT_INITIATED}: {@code WAITING_FOR_CONNECTION_COMPLETION}
	 * while the TCP connect is pending, {@code CONNECTED} if it completed between
	 * {@link #connect} and this pass.
	 * </p>
	 *
	 * @param connection the connection to register
	 */
	private void register(StdRxConnection connection) {
		SocketChannel socketChannel = connection.getSocketChannel();
		try {
			SelectionKey selectionKey = socketChannel.register(selector, 0);
			selectionKey.attach(connection);
			connection.setSelectionKey(selectionKey);

			if(connection.state == State.NOT_INITIATED) {
				if(socketChannel.isConnectionPending()) {
					connection.connect();
				}
				else if(socketChannel.isConnected()) {
					connection.state = State.CONNECTED;
				}
			}
		}
		catch (IOException e) {
			System.err.println("[StdRxClient] Failed to register connection: " + e.getMessage());
			LOG.record(EXCEPTION, StdRxClient.class, null, "StdRxClient", "Failed to register connection: " + e.getMessage(), LOG.format(e));
			connection.close();
			finalize(connection);
		}
	}


	/**
	 * Close the socket, cancel the key (if registered), mark {@code CLOSED} and
	 * drop the connection from the pool. <b>LOOP ONLY</b>.
	 *
	 * @param connection the connection to finalize
	 */
	private void finalize(StdRxConnection connection) {
		SocketChannel socketChannel = connection.getSocketChannel();
		SelectionKey key = socketChannel.keyFor(selector);
		if(key != null) { key.cancel(); }
		try { socketChannel.close(); }
		catch (IOException e) {
			e.printStackTrace();
			LOG.record(WARNING, StdRxClient.class, null, "StdRxClient", "Failed to close socket channel", LOG.format(e));
		}
		connection.state = State.CLOSED;
		pool.remove(connection);
		if(connection == primaryConnection) { primaryConnection = null; }
	}


	/**
	 * Last run of the loop: finalize every connection, close the selector, fire
	 * the stopping event. <b>LOOP ONLY</b>.
	 */
	void close() {
		for(StdRxConnection connection : pool) {
			connection.close();
			finalize(connection);
		}
		try { selector.close(); }
		catch (IOException e) {
			e.printStackTrace();
			LOG.record(WARNING, StdRxClient.class, null, "StdRxClient", "Failed to close selector", LOG.format(e));
		}
		SiEventListener event = stopping;
		if(event != null) { event.onHappened(); }
	}


	/**
	 * @return number of pooled connections (unregistered, live or closing)
	 */
	public int getConnectionCount() {
		return pool.size();
	}


	/**
	 * Legacy: request sending on the primary connection.
	 */
	@Override
	public void send() {
		StdRxConnection connection = primaryConnection;
		if(connection != null) { connection.send(); }
	}


	/**
	 * Legacy: request receiving on the primary connection.
	 */
	@Override
	public void receive() {
		StdRxConnection connection = primaryConnection;
		if(connection != null) { connection.receive(); }
	}


	/**
	 * Legacy: (re)request connection completion on the primary connection.
	 */
	public void connect() {
		StdRxConnection connection = primaryConnection;
		if(connection != null) { connection.connect(); }
	}


	/**
	 * Request the loop to stop; returns immediately. The loop's last run closes
	 * every connection and the selector, then fires {@code stopping}.
	 */
	@Override
	public void stop(SiEventListener onStopped) throws Exception {
		this.stopping = onStopped;
		isRunning.set(false);
		selector.wakeup();
	}


	@Override
	public void keySelectorWakeup() {
		selector.wakeup();
	}
}
