package com.s8.core.web.helium.plain;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.s8.core.arch.silicon.Event;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.rx.std.Need;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxConnection;


/**
 * <h1>PlainClient</h1>
 * <p>
 * Un-encrypted client layer: drop-in replacement of {@code SslClient} for
 * links that live inside a controlled LAN (typically router → target server).
 * It wraps an {@link StdRxClient} and inserts a {@link PlainConnection}
 * between each transport connection and the layer above, so that HTTP/2 (which
 * expects the services of the SSL layer) can run directly over TCP.
 * </p>
 *
 * <h2>Lost-wakeup protection</h2>
 * <p>
 * The client registers a loop hook on the Rx client that re-asserts the SEND
 * need of every connection whose {@link PlainConnection#isSendPending()} is
 * true. This closes the race where another thread (e.g. the router's front
 * selector loop) requests a send on a backend connection while the Rx loop is
 * finishing a write and about to clear the SEND need (see
 * {@link PlainConnection} for details).
 * </p>
 *
 * <h2>Modes</h2>
 * <p>
 * Both {@link HeClient} modes are supported: legacy primary connection
 * (handler given by {@link #bindHandler}, opened by {@link #start()}) and
 * multi-connection ({@link #connect}).
 * </p>
 *
 * @author pc
 */
public class PlainClient implements HeClient {


	private final StdRxClient rxClient;

	private final boolean isVerbose;

	private HeEndpointHandler handler;

	/**
	 * live adapters, scanned by the loop hook
	 */
	private final List<PlainConnection> connections = new CopyOnWriteArrayList<>();


	/**
	 * <p>
	 * Create the plain client over an Rx client and install the lost-wakeup
	 * protection hook on it.
	 * </p>
	 *
	 * @param rxClient  the transport client
	 * @param isVerbose verbosity of this layer
	 */
	public PlainClient(StdRxClient rxClient, boolean isVerbose) {
		super();
		this.rxClient = rxClient;
		this.isVerbose = isVerbose;

		/* legacy primary connection */
		rxClient.bindHandler(rxConnection -> createPlainConnection(rxConnection, handler));

		/* 
		 * lost-wakeup protection + housekeeping. The SEND need is re-asserted only
		 * when the transport has actually dropped it, otherwise a pending send on a
		 * connection that is not yet connected would wake the selector up at every
		 * iteration (busy loop).
		 */
		rxClient.addSelectLoopHook(() -> {
			for(PlainConnection connection : connections) {
				if(connection.isClosed()) {
					connections.remove(connection);
				}
				else if(connection.isSendPending()) {
					HeConnection transport = connection.getTransport();
					if(transport instanceof StdRxConnection && !((StdRxConnection) transport).hasNeed(Need.SEND)) {
						connection.send();
					}
				}
			}
		});
	}


	/**
	 * Build the adapter over a transport connection and bind it to the handler
	 * produced by {@code upperHandler}.
	 *
	 * @param rxConnection the transport connection
	 * @param upperHandler the factory of the connection handler of the layer
	 *                     above (receives the plain connection)
	 * @return the plain connection
	 * @throws HeException if the upper layer fails to create its handler
	 */
	private PlainConnection createPlainConnection(HeConnection rxConnection, HeEndpointHandler upperHandler) throws HeException {
		if(upperHandler == null) {
			throw new HeException("[PlainClient] No handler bound");
		}
		PlainConnection connection = new PlainConnection(rxConnection, isVerbose);
		connection.bind(upperHandler.createConnectionHandler(connection));
		connections.add(connection);
		return connection;
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: declare the handler of the primary connection.
	 * </p>
	 */
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	/**
	 * Open a new plain connection (see {@link HeClient#connect}).
	 *
	 * @return the plain connection
	 */
	@Override
	public HeConnection connect(String host, int port, HeEndpointHandler upperHandler) throws IOException {
		PlainConnection[] capture = new PlainConnection[1];
		rxClient.connect(host, port, rxConnection -> {
			PlainConnection connection = createPlainConnection(rxConnection, upperHandler);
			capture[0] = connection;
			return connection;
		});
		return capture[0];
	}


	@Override
	public void start() throws Exception {
		rxClient.start();
	}


	@Override
	public void stop(Event stopping) throws Exception {
		rxClient.stop(stopping);
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: request sending on the primary connection.
	 * </p>
	 */
	@Override
	public void send() {
		rxClient.send();
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: request receiving on the primary connection.
	 * </p>
	 */
	@Override
	public void receive() {
		rxClient.receive();
	}


	@Override
	public String getName() {
		return rxClient.getName();
	}


	/**
	 * @return the transport client this plain client is built on
	 */
	public StdRxClient getTransportClient() {
		return rxClient;
	}


	/**
	 * @return the number of live (not yet closed) plain connections
	 */
	public int getConnectionCount() {
		int count = 0;
		for(PlainConnection connection : connections) {
			if(!connection.isClosed()) { count++; }
		}
		return count;
	}
}
