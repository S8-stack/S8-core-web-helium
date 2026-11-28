package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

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
 * <li><b>Loop-owned selector</b>: the selector is touched by the loop thread
 * only. {@link #connect} does not register anything: it pushes a new,
 * <i>unregistered</i> entry to the (concurrent) pool and wakes the selector up.
 * The loop then traverses the pool and, for every entry, either registers it
 * (first pass of a new entry), finalizes it (closing), or refreshes its interest
 * ops; only then does it select and dispatch ready ops. No lock is ever taken
 * around {@code select()}, and the loop may legitimately sit in
 * {@code select()} for as long as the network is quiet.</li>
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
 * <h2>Registration performed by the loop, result awaited by the caller</h2>
 * <p>
 * The shared {@link StdRxConnection} takes its {@link SelectionKey} as a
 * {@code final} constructor argument, so a connection object can only exist
 * once its channel is registered, and registration belongs to the loop thread.
 * {@link #connect} therefore pushes a {@link Entry} carrying the connected (or
 * connecting) channel and the handler factory, wakes the selector up, and waits
 * on the entry's latch until the loop has registered the channel, built the
 * connection, bound and initialized it. The wait lasts one selector wakeup
 * (sub-millisecond): the loop never sleeps while an unregistered entry is in the
 * pool. The {@link HeClient#connect} contract (synchronous return of the
 * connection so that upper layers build their stack on the caller thread) is
 * thus preserved.
 * </p>
 * <p>
 * Two situations are handled inline on the caller thread instead, because no
 * other thread could perform the registration: when {@code connect} is invoked
 * <i>from the loop thread itself</i> (a handler re-connecting during an I/O
 * callback), and when the loop has not been started yet (the selector is idle
 * and nobody else touches it). If the client is stopped while a caller waits,
 * the caller gets an {@link IOException}.
 * </p>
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
 * and {@link #addSelectLoopHook} are thread-safe. The pool is a
 * {@link CopyOnWriteArrayList}: additions ({@link #connect}, any thread) and
 * removals (loop thread) are atomic, and the loop iterates over a consistent
 * snapshot at every iteration.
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
	 * <h1>Entry</h1>
	 * <p>
	 * Entry of the connection pool. An entry is created by {@link #connect} in
	 * the <b>unregistered</b> state (channel opened and connect initiated, no
	 * connection object yet) and is completed by the loop thread
	 * ({@link #register(Entry)}), which registers the channel, builds the
	 * connection, binds it to the handler produced by the factory and
	 * initializes it. The latch is released at that point (or on failure), and
	 * the thread blocked in {@link #connect} resumes.
	 * </p>
	 * <p>
	 * Fields written by the loop and read by the connecting thread are
	 * {@code volatile}; the latch provides the happens-before edge for the
	 * final hand-over.
	 * </p>
	 */
	private static class Entry {

		/** target, for diagnostics */
		final String host;

		final int port;

		/** non-blocking channel, connect already initiated */
		final SocketChannel socketChannel;

		/** {@code true} when {@code SocketChannel.connect} completed immediately */
		final boolean isEstablished;

		/** factory of the handler of the layer above */
		final HeEndpointHandler factory;

		/** released once the entry is registered (or failed) */
		final CountDownLatch latch = new CountDownLatch(1);

		/** set by the loop once registered */
		volatile StdRxConnection connection;

		/** set by the loop once registered (needed to notify upper layers) */
		volatile HeConnectionHandler handler;

		/** set by the loop when registration failed */
		volatile IOException failure;

		Entry(String host, int port, SocketChannel socketChannel, boolean isEstablished, HeEndpointHandler factory) {
			this.host = host;
			this.port = port;
			this.socketChannel = socketChannel;
			this.isEstablished = isEstablished;
			this.factory = factory;
		}

		/** @return {@code true} once the loop has produced the connection */
		boolean isRegistered() {
			return connection != null;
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

	/**
	 * The selector. <b>LOOP THREAD ONLY</b>, except for {@code wakeup()} which
	 * is thread-safe and the only selector method other threads ever call.
	 */
	private final Selector selector;

	/**
	 * Pool of connections: unregistered entries pushed by {@link #connect},
	 * live connections, and closing connections not yet finalized. Concurrent:
	 * appended by any thread, traversed and pruned by the loop thread.
	 */
	private final List<Entry> pool = new CopyOnWriteArrayList<>();

	/**
	 * Hooks executed by the loop at every iteration (thread-safe list).
	 */
	private final List<Runnable> loopHooks = new CopyOnWriteArrayList<>();

	private final AtomicBoolean isRunning = new AtomicBoolean(false);

	private final AtomicBoolean isLoopStarted = new AtomicBoolean(false);

	/**
	 * {@code true} once {@link #finalizeStop()} has run: the selector is closed
	 * and no entry will ever be registered again.
	 */
	private volatile boolean isTerminated = false;

	/**
	 * The thread currently running the loop iteration (volatile so that
	 * {@link #connect} can detect re-entrance from an I/O callback, whichever
	 * engine thread hosts the loop).
	 */
	private volatile Thread loopThread;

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
	 * Open a new connection (see {@link HeClient#connect}).
	 * </p>
	 * <ol>
	 * <li>a non-blocking {@link SocketChannel} is created and {@code connect}
	 * is initiated (never blocks on the network);</li>
	 * <li>an <b>unregistered</b> {@link Entry} is pushed to the pool and the
	 * selector is woken up: that is all this method does to the selector;</li>
	 * <li>the loop thread, in its next iteration, registers the channel, builds
	 * the {@link StdRxConnection}, binds it to the handler produced by the given
	 * endpoint handler and initializes it (which cascades {@code initialize()}
	 * to all upper layers), then releases the entry's latch;</li>
	 * <li>this method returns the connection once the latch is released.</li>
	 * </ol>
	 * <p>
	 * The handler factory is therefore invoked <b>on the loop thread</b>, not on
	 * the caller thread. When invoked from the loop thread itself, or before the
	 * loop is started, step 3 is performed inline by the caller (see class
	 * documentation).
	 * </p>
	 * <p>
	 * The connection returned is the <b>Rx connection</b>; upper layers wrap it.
	 * </p>
	 *
	 * @throws IOException if the socket cannot be opened, if the upper layer
	 *                     fails to create its handler, or if the client is
	 *                     stopped before the registration happens
	 */
	@Override
	public StdRxConnection connect(String host, int port, HeEndpointHandler connectionHandlerFactory) throws IOException {

		if(isTerminated) {
			throw new IOException("[StdRxClient] Client is stopped");
		}

		SocketChannel socketChannel = SocketChannel.open();
		socketChannel.configureBlocking(false);
		boolean isEstablished = socketChannel.connect(new InetSocketAddress(host, port));

		Entry entry = new Entry(host, port, socketChannel, isEstablished, connectionHandlerFactory);

		boolean isInline = Thread.currentThread() == loopThread || !isLoopStarted.get();
		if(isInline) {
			/* nobody else can do it: selector is idle (not started) or this is the loop thread */
			pool.add(entry);
			register(entry);
		}
		else {
			pool.add(entry);
			selector.wakeup();
			if(isTerminated) {
				/* the loop finalized while we were pushing: it will never see the entry */
				fail(entry, new IOException("[StdRxClient] Client is stopped"));
				pool.remove(entry);
			}
			try {
				entry.latch.await();
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IOException("[StdRxClient] Interrupted while waiting for registration", e);
			}
		}

		if(entry.failure != null) {
			throw entry.failure;
		}

		if(isVerbose) {
			System.out.println("[StdRxClient] connection initiated towards " + host + ":" + port);
		}
		return entry.connection;
	}


	/**
	 * <p>
	 * Complete an unregistered entry. <b>LOOP THREAD ONLY</b> (or caller thread
	 * when inline, see {@link #connect}). Registers the channel with interest
	 * ops 0 (they are computed by the connection), builds the connection, binds
	 * and initializes it, switches it to {@code WAITING_FOR_CONNECTION_COMPLETION}
	 * when the TCP connect is still pending so the loop observes OP_CONNECT,
	 * and releases the latch.
	 * </p>
	 * <p>
	 * On failure the channel is closed, the entry is removed from the pool, the
	 * failure is recorded and the latch released, so the connecting thread
	 * rethrows.
	 * </p>
	 *
	 * @param entry the entry to register
	 */
	private void register(Entry entry) {
		SelectionKey selectionKey = null;
		try {
			selectionKey = entry.socketChannel.register(selector, 0);

			StdRxConnection connection = new StdRxConnection(this, name, selectionKey, entry.socketChannel, connectionConfig);
			selectionKey.attach(connection);

			HeConnectionHandler connectionHandler;
			try {
				connectionHandler = entry.factory.createConnectionHandler(connection);
			}
			catch (HeException e) {
				throw new IOException("[StdRxClient] Failed to create connection handler: " + e.getMessage(), e);
			}

			connection.bind(connectionHandler);
			connection.initialize();

			/*
			 * initialize() sets the state from socketChannel.isConnected(); when the
			 * connection is still pending, switch to WAITING_FOR_CONNECTION_COMPLETION so
			 * the loop observes OP_CONNECT.
			 */
			if(!entry.isEstablished) {
				connection.connect();
			}

			entry.handler = connectionHandler;
			entry.connection = connection;
			entry.latch.countDown();
		}
		catch (IOException e) {
			if(selectionKey != null) { selectionKey.cancel(); }
			try { entry.socketChannel.close(); } catch (IOException ignored) { }
			pool.remove(entry);
			fail(entry, e);
		}
	}


	/**
	 * Record a registration failure and release the connecting thread.
	 */
	private void fail(Entry entry, IOException e) {
		entry.failure = e;
		entry.latch.countDown();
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
	 * <li>traverse the pool: register unregistered entries, finalize connections
	 * flagged {@code CLOSING} (and drop them from the pool), refresh interest ops
	 * of the others;</li>
	 * <li>select (blocks until a network event, a {@code wakeup()} or the safety
	 * timeout);</li>
	 * <li>dispatch ready ops to connections.</li>
	 * </ol>
	 * <p>
	 * Because {@link #connect} wakes the selector up right after pushing an
	 * entry, an unregistered entry is picked up by step 2 of the very next
	 * iteration, whether the loop was blocked in {@code select()} or not (a
	 * wakeup issued outside {@code select()} makes the next {@code select()}
	 * return immediately).
	 * </p>
	 */
	void runLoopIteration() {
		loopThread = Thread.currentThread();
		try {
			for(Runnable hook : loopHooks) {
				try { hook.run(); } catch (Throwable t) { t.printStackTrace(); }
			}

			/* CopyOnWriteArrayList: iteration over a snapshot, removals are safe */
			for(Entry entry : pool) {
				if(!entry.isRegistered()) {
					register(entry);
				}
				else {
					StdRxConnection connection = entry.connection;
					if(connection.state == StdRxConnection.State.CLOSING || !connection.getSocketChannel().isOpen()) {
						finalizeConnection(entry);
					}
					else {
						connection.updateInterestOps();
					}
				}
			}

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
		finally {
			loopThread = null;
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
	 * @param entry the pool entry to finalize (registered)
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
		pool.remove(entry);
		if(connection == primaryConnection) { primaryConnection = null; }
		if(isVerbose) {
			System.out.println("[StdRxClient] connection finalized, remaining: " + getConnectionCount());
		}
	}


	/**
	 * @return the number of connections currently in the pool (pushed but not
	 *         yet registered, initiated, connected, or closing but not yet
	 *         finalized)
	 */
	public int getConnectionCount() {
		return pool.size();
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
	 * Last step of the loop after {@link #stop(Event)}: fail entries not yet
	 * registered (releasing their connecting threads), close every connection,
	 * close the selector, fire the stopping event. <b>LOOP THREAD ONLY</b>.
	 */
	private void finalizeStop() {
		isTerminated = true;
		for(Entry entry : pool) {
			if(!entry.isRegistered()) {
				try { entry.socketChannel.close(); } catch (IOException ignored) { }
				pool.remove(entry);
				fail(entry, new IOException("[StdRxClient] Client stopped before registration"));
			}
			else {
				entry.connection.close();
				finalizeConnection(entry);
			}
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
