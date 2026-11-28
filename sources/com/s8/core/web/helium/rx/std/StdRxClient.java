package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

import com.s8.core.arch.silicon.Event;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.arch.silicon.watch.WatchSiTask;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnection;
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
 * Reactive (NIO, non-blocking) <b>multi-connection</b> TCP client. It is the
 * client-side counterpart of {@link StdRxServer}: one selector, one selection
 * loop, and a pool of {@link StdRxConnection} that are all driven by that loop.
 * </p>
 *
 * <h2>Why a rewrite</h2>
 * <p>
 * The previous implementation hosted a single, blocking-connected connection in
 * a dedicated thread, and was only a mock-up used by round-trip tests. Clients
 * are now on the production critical path (an HTTP/2 router must open one
 * outgoing connection per incoming one), hence the following features:
 * </p>
 * <ul>
 * <li><b>Many connections</b>: {@link #connect(String, int, HeEndpointHandler)}
 * may be called any number of times, from any thread, while the loop is
 * running.</li>
 * <li><b>Non-blocking connect</b>: sockets are put in non-blocking mode before
 * {@link SocketChannel#connect} so the caller never blocks on the network; the
 * connection completion is observed by the loop (OP_CONNECT).</li>
 * <li><b>Safe registration</b>: registering a channel with a selector blocks
 * while that selector is inside {@code select()}. A {@link ReentrantLock} guard
 * is taken by registering threads <i>and</i> by the loop around its
 * {@code select()} call, combined with a {@code wakeup()}, so registration
 * cannot dead-lock nor wait a full select cycle.</li>
 * <li><b>Closing finalization</b>: {@link StdRxConnection#close()} only flags
 * the connection as {@code CLOSING}; the shared connection class finalizes it
 * only when a ready operation shows up, which never happens since interest ops
 * are cleared in that state. The loop therefore finalizes closing connections
 * itself (socket close, key cancellation, pool removal).</li>
 * <li><b>Loop hooks</b>: upper layers may register a {@link Runnable} executed
 * at every loop iteration, before interest ops are refreshed. This is used by
 * the plain (non-SSL) adapter layer to re-assert a SEND need that the shared
 * {@link StandardRxOutbound} may have cleared right after another thread
 * requested it (lost-wakeup race on {@code clearNeed(SEND)}).</li>
 * <li><b>Hosting</b>: the loop runs either in a dedicated daemon thread
 * (default) or as a {@link WatchSiTask} of a {@link SiliconEngine} when one is
 * supplied, exactly like the server does.</li>
 * </ul>
 *
 * <h2>Legacy mode</h2>
 * <p>
 * The historical single-connection behaviour is preserved: when constructed
 * with {@link #StdRxClient(HeWebConfiguration)}, {@link #start()} automatically
 * opens a <i>primary</i> connection towards {@code configuration.host} and
 * {@code configuration.port} using the handler given to
 * {@link #bindHandler(HeEndpointHandler)}; {@link #send()} and
 * {@link #receive()} address that primary connection. Pass {@code false} as
 * {@code isAutoConnecting} to disable this and use the client purely in
 * multi-connection mode.
 * </p>
 *
 * <h2>Threading</h2>
 * <p>
 * All I/O callbacks (handlers' {@code onReceived}, {@code onSending}, ...) are
 * executed on the loop thread ("ENDPOINT OPERATED"). {@link #connect},
 * {@link #send}, {@link #receive}, {@link #stop}, {@link #keySelectorWakeup}
 * and {@link #addSelectLoopHook} are thread-safe.
 * </p>
 *
 * @author pc
 */
public class StdRxClient implements HeClient, RxEndpoint {


	/**
	 * Default idle period of the loop (ms) when nothing wakes the selector up.
	 * The loop never relies on this timeout for correctness (every state change
	 * calls {@link #keySelectorWakeup()}); it is only a safety net that keeps the
	 * loop responsive to {@link #stop(Event)} and to loop hooks.
	 */
	public final static long SELECT_TIMEOUT_MS = 500;


	/**
	 * Entry of the connection pool, pairing a connection with the handler that
	 * was bound to it (the handler is needed to notify upper layers when the
	 * connection is finalized by the loop).
	 */
	private static class Entry {

		final StdRxConnection connection;

		final HeConnectionHandler handler;

		Entry(StdRxConnection connection, HeConnectionHandler handler) {
			this.connection = connection;
			this.handler = handler;
		}
	}


	private final String name;

	/**
	 * host of the legacy primary connection
	 */
	public final String host;

	/**
	 * port of the legacy primary connection
	 */
	private final int port;

	private final boolean isAutoConnecting;

	private RxConnectionConfiguration connectionConfig;

	private boolean isVerbose;

	/**
	 * optional engine hosting the loop; {@code null} means dedicated thread
	 */
	private final SiliconEngine ng;

	private final Selector selector;

	/**
	 * Guard taken around {@code select()} by the loop and around channel
	 * registration by other threads (see class documentation).
	 */
	private final ReentrantLock selectorGuard = new ReentrantLock();

	/**
	 * Pool of live connections. Only accessed by the loop thread, except for
	 * additions in {@link #connect} which are made under {@link #poolLock}.
	 */
	private final List<Entry> pool = new ArrayList<>();

	private final Object poolLock = new Object();

	/**
	 * Hooks executed by the loop at every iteration (thread-safe list).
	 */
	private final List<Runnable> loopHooks = new CopyOnWriteArrayList<>();

	private final AtomicBoolean isRunning = new AtomicBoolean(false);

	private final AtomicBoolean isLoopStarted = new AtomicBoolean(false);

	/**
	 * Legacy primary connection handler and connection
	 */
	private HeEndpointHandler handler;

	private volatile StdRxConnection primaryConnection;

	private final Object stoppingLock = new Object();

	private Event stoppingEvent;


	/**
	 * <p>
	 * <b>Legacy constructor</b>: client that automatically connects, on
	 * {@link #start()}, to the host and port of the configuration, with the
	 * handler bound via {@link #bindHandler(HeEndpointHandler)}. The loop runs in
	 * a dedicated daemon thread.
	 * </p>
	 *
	 * @param configuration the web configuration (name, host, port, rx layer)
	 * @throws UncheckedIOException if the selector cannot be opened
	 */
	public StdRxClient(HeWebConfiguration configuration) {
		this(configuration, true, null);
	}


	/**
	 * <p>
	 * Client with explicit choice of the legacy auto-connect behaviour. The loop
	 * runs in a dedicated daemon thread.
	 * </p>
	 *
	 * @param configuration    the web configuration (name, host, port, rx layer)
	 * @param isAutoConnecting if {@code true}, {@link #start()} opens the primary
	 *                         connection towards the configured host and port;
	 *                         if {@code false}, connections are only opened
	 *                         through {@link #connect}
	 * @throws UncheckedIOException if the selector cannot be opened
	 */
	public StdRxClient(HeWebConfiguration configuration, boolean isAutoConnecting) {
		this(configuration, isAutoConnecting, null);
	}


	/**
	 * <p>
	 * Fully parameterized constructor.
	 * </p>
	 *
	 * @param configuration    the web configuration (name, host, port, rx layer)
	 * @param isAutoConnecting if {@code true}, {@link #start()} opens the primary
	 *                         connection towards the configured host and port
	 * @param ng               the engine whose watch unit hosts the loop, or
	 *                         {@code null} to run the loop in a dedicated daemon
	 *                         thread
	 * @throws UncheckedIOException if the selector cannot be opened (constructors
	 *                              stay unchecked so that legacy anonymous
	 *                              subclasses keep compiling)
	 */
	public StdRxClient(HeWebConfiguration configuration, boolean isAutoConnecting, SiliconEngine ng) {
		super();
		this.name = configuration.name;
		this.host = configuration.host;
		this.port = configuration.port;
		this.isAutoConnecting = isAutoConnecting;
		this.ng = ng;
		initialize(configuration.rxLayer);

		/* selector is created upfront so that connect() can be called before start() */
		try {
			this.selector = Selector.open();
		}
		catch (IOException e) {
			throw new UncheckedIOException("[StdRxClient] Failed to open selector", e);
		}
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
	 * <p>
	 * <b>Legacy mode</b>: declare the handler of the primary connection opened
	 * by {@link #start()}.
	 * </p>
	 */
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	/**
	 * <p>
	 * Start the selection loop (dedicated daemon thread, or watch task of the
	 * engine given at construction) and, in legacy auto-connect mode, open the
	 * primary connection towards the configured host and port.
	 * </p>
	 * <p>
	 * Idempotent with respect to the loop: calling {@code start()} twice does not
	 * start a second loop.
	 * </p>
	 */
	@Override
	public void start() throws IOException, HeException {
		startRxLayer();
	}


	/**
	 * Start the loop and the legacy primary connection (see {@link #start()}).
	 *
	 * @throws IOException if the primary connection cannot be initiated
	 * @throws HeException if the primary handler fails to create its connection
	 *                     handler
	 */
	public void startRxLayer() throws IOException, HeException {
		startLoop();
		if(isAutoConnecting && primaryConnection == null) {
			if(handler == null) {
				throw new HeException("[StdRxClient] No handler bound for the primary connection");
			}
			primaryConnection = connect(host, port, handler);
		}
	}


	/**
	 * Launch the loop once, in the configured hosting mode.
	 */
	private void startLoop() {
		if(isLoopStarted.compareAndSet(false, true)) {
			isRunning.set(true);
			if(ng != null) {
				ng.pushWatchTask(new LoopTask());
			}
			else {
				Thread thread = new Thread(() -> {
					while(isRunning.get()) { runLoopIteration(); }
					finalizeStop();
				}, "StdRxClient[" + name + "]");
				thread.setDaemon(true);
				thread.start();
			}
		}
	}


	/**
	 * Watch task hosting the loop inside a {@link SiliconEngine}: each run
	 * performs one loop iteration and reschedules itself while running.
	 */
	private class LoopTask implements WatchSiTask {

		@Override
		public String describe() {
			return "StdRxClient[" + name + "] selection loop";
		}

		@Override
		public WatchSiTask run() {
			if(isRunning.get()) {
				runLoopIteration();
				return this;
			}
			else {
				finalizeStop();
				return null;
			}
		}
	}


	/**
	 * <p>
	 * Open a new connection (see {@link HeClient#connect}). The whole stack is
	 * built synchronously on the caller thread:
	 * </p>
	 * <ol>
	 * <li>a non-blocking {@link SocketChannel} is created and
	 * {@code connect} is initiated;</li>
	 * <li>the channel is registered with the selector (under the registration
	 * guard, see class documentation);</li>
	 * <li>a {@link StdRxConnection} is created, bound to the handler produced by
	 * the given endpoint handler, and initialized (which cascades
	 * {@code initialize()} to all upper layers);</li>
	 * <li>the connection is added to the pool and the selector is woken up so the
	 * loop starts observing OP_CONNECT.</li>
	 * </ol>
	 * <p>
	 * The connection returned is the <b>Rx connection</b>; upper layers wrap it.
	 * </p>
	 */
	@Override
	public StdRxConnection connect(String host, int port, HeEndpointHandler connectionHandlerFactory) throws IOException {

		SocketChannel socketChannel = SocketChannel.open();
		socketChannel.configureBlocking(false);
		boolean isEstablished = socketChannel.connect(new InetSocketAddress(host, port));

		SelectionKey selectionKey = register(socketChannel);

		StdRxConnection connection = new StdRxConnection(this, name, selectionKey, socketChannel, connectionConfig);
		selectionKey.attach(connection);

		HeConnectionHandler connectionHandler;
		try {
			connectionHandler = connectionHandlerFactory.createConnectionHandler(connection);
		}
		catch (HeException e) {
			selectionKey.cancel();
			socketChannel.close();
			throw new IOException("[StdRxClient] Failed to create connection handler: " + e.getMessage(), e);
		}

		connection.bind(connectionHandler);
		connection.initialize();

		/*
		 * initialize() sets the state from socketChannel.isConnected(); when the
		 * connection is still pending, switch to WAITING_FOR_CONNECTION_COMPLETION so
		 * the loop observes OP_CONNECT.
		 */
		if(!isEstablished) {
			connection.connect();
		}

		synchronized (poolLock) { pool.add(new Entry(connection, connectionHandler)); }

		if(isVerbose) {
			System.out.println("[StdRxClient] connection initiated towards " + host + ":" + port);
		}

		selector.wakeup();
		return connection;
	}


	/**
	 * Register a channel with the selector without dead-locking against a loop
	 * blocked in {@code select()}: take the guard (so the loop cannot re-enter
	 * {@code select()}), wake the selector up (so the loop leaves a pending
	 * {@code select()}), then register.
	 *
	 * @param socketChannel the channel to register (interest ops left to 0, they
	 *                      are computed by the connection)
	 * @return the selection key
	 * @throws IOException if registration fails
	 */
	private SelectionKey register(SocketChannel socketChannel) throws IOException {
		selectorGuard.lock();
		try {
			selector.wakeup();
			return socketChannel.register(selector, 0);
		}
		finally {
			selectorGuard.unlock();
		}
	}


	/**
	 * <p>
	 * Register a hook executed by the loop at the beginning of every iteration
	 * (on the loop thread, before interest ops are refreshed). Hooks must be
	 * cheap and must never block.
	 * </p>
	 *
	 * @param hook the hook to add
	 */
	public void addSelectLoopHook(Runnable hook) {
		loopHooks.add(hook);
		selector.wakeup();
	}


	/**
	 * Remove a previously registered hook.
	 *
	 * @param hook the hook to remove
	 */
	public void removeSelectLoopHook(Runnable hook) {
		loopHooks.remove(hook);
	}


	/**
	 * <p>
	 * One iteration of the selection loop. <b>LOOP THREAD ONLY</b>.
	 * </p>
	 * <ol>
	 * <li>run hooks;</li>
	 * <li>finalize connections flagged {@code CLOSING} (and drop them from the
	 * pool);</li>
	 * <li>refresh interest ops of all connections;</li>
	 * <li>select (under the registration guard);</li>
	 * <li>dispatch ready ops to connections.</li>
	 * </ol>
	 */
	void runLoopIteration() {
		try {
			for(Runnable hook : loopHooks) {
				try { hook.run(); } catch (Throwable t) { t.printStackTrace(); }
			}

			List<Entry> snapshot;
			synchronized (poolLock) { snapshot = new ArrayList<>(pool); }

			for(Entry entry : snapshot) {
				StdRxConnection connection = entry.connection;
				if(connection.state == StdRxConnection.State.CLOSING || !connection.getSocketChannel().isOpen()) {
					finalizeConnection(entry);
				}
				else {
					connection.updateInterestOps();
				}
			}

			/* guard lets registering threads interleave safely (see register()) */
			selectorGuard.lock();
			selectorGuard.unlock();

			selector.select(SELECT_TIMEOUT_MS);

			Set<SelectionKey> selectedKeys = selector.selectedKeys();
			Iterator<SelectionKey> iterator = selectedKeys.iterator();
			while(iterator.hasNext()) {
				SelectionKey key = iterator.next();
				iterator.remove();
				if(key.isValid()) {
					Object attachment = key.attachment();
					if(attachment instanceof StdRxConnection) {
						((StdRxConnection) attachment).processReadyOps();
					}
				}
			}
		}
		catch (Throwable t) {
			t.printStackTrace();
		}
	}


	/**
	 * <p>
	 * Finalize a connection whose closing has been requested: close the socket,
	 * cancel its key, mark it {@code CLOSED} and remove it from the pool.
	 * <b>LOOP THREAD ONLY</b>.
	 * </p>
	 * <p>
	 * Rationale: the shared {@link StdRxConnection} performs these steps only
	 * when a ready op shows up while in {@code CLOSING} state, which cannot happen
	 * because its interest ops are empty in that state.
	 * </p>
	 *
	 * @param entry the pool entry to finalize
	 */
	private void finalizeConnection(Entry entry) {
		StdRxConnection connection = entry.connection;
		try {
			SocketChannel channel = connection.getSocketChannel();
			SelectionKey key = channel.keyFor(selector);
			if(key != null) { key.cancel(); }
			if(channel.isOpen()) { channel.close(); }
		}
		catch (IOException e) {
			if(isVerbose) { e.printStackTrace(); }
		}
		connection.state = StdRxConnection.State.CLOSED;
		synchronized (poolLock) { pool.remove(entry); }
		if(connection == primaryConnection) { primaryConnection = null; }
		if(isVerbose) {
			System.out.println("[StdRxClient] connection finalized, remaining: " + getConnectionCount());
		}
	}


	/**
	 * @return the number of connections currently in the pool (initiated,
	 *         connected or closing but not yet finalized)
	 */
	public int getConnectionCount() {
		synchronized (poolLock) { return pool.size(); }
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: request sending on the primary connection.
	 * </p>
	 */
	@Override
	public void send() {
		StdRxConnection connection = primaryConnection;
		if(connection != null) { connection.send(); }
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: request receiving on the primary connection.
	 * </p>
	 */
	@Override
	public void receive() {
		StdRxConnection connection = primaryConnection;
		if(connection != null) { connection.receive(); }
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: (re)request connection completion on the primary
	 * connection.
	 * </p>
	 */
	public void connect() {
		StdRxConnection connection = primaryConnection;
		if(connection != null) { connection.connect(); }
	}


	/**
	 * @return the legacy primary connection, or {@code null} when none is open
	 */
	public HeConnection getPrimaryConnection() {
		return primaryConnection;
	}


	/**
	 * <p>
	 * Request the loop to stop. All pooled connections are closed and finalized
	 * by the loop, then the selector is closed and the stopping event (if any)
	 * is fired.
	 * </p>
	 * <p>
	 * Thread-safe; returns immediately.
	 * </p>
	 */
	@Override
	public void stop(Event stopping) throws Exception {
		synchronized (stoppingLock) { this.stoppingEvent = stopping; }
		isRunning.set(false);
		selector.wakeup();
	}


	/**
	 * Last step of the loop after {@link #stop(Event)}: close every connection,
	 * close the selector, fire the stopping event. <b>LOOP THREAD ONLY</b>.
	 */
	private void finalizeStop() {
		List<Entry> snapshot;
		synchronized (poolLock) { snapshot = new ArrayList<>(pool); }
		for(Entry entry : snapshot) {
			entry.connection.close();
			finalizeConnection(entry);
		}
		try { selector.close(); } catch (IOException e) { if(isVerbose) { e.printStackTrace(); } }
		Event event;
		synchronized (stoppingLock) { event = stoppingEvent; }
		if(event != null) { event.onHappen(); }
	}


	/**
	 * Wake the selector up so that pending need changes are observed.
	 * Thread-safe.
	 */
	@Override
	public void keySelectorWakeup() {
		selector.wakeup();
	}
}
