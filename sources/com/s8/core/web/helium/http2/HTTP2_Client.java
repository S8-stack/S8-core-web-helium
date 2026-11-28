package com.s8.core.web.helium.http2;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.s8.core.arch.silicon.Event;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.client.Http2ClientConnection;
import com.s8.core.web.helium.http2.client.Http2ClientController;


/**
 * <h1>HTTP2_Client</h1>
 * <p>
 * HTTP/2 client endpoint: the client-side counterpart of {@link HTTP2_Server}.
 * It runs over any {@link HeClient} transport (an {@code SslClient} for
 * encrypted links, a {@code PlainClient} for un-encrypted LAN links) and
 * creates one {@link Http2ClientConnection} per transport connection.
 * </p>
 *
 * <h2>Usage</h2>
 * <pre>
 * StdRxClient rx = new StdRxClient(config, false);
 * HTTP2_Client client = new HTTP2_Client(new PlainClient(rx, false), config);
 * client.start();
 * Http2ClientConnection connection = client.connect("target", 8080, new Http2ClientController() {
 *     public void onClosed(String cause) { ... }
 * });
 * connection.send(request, new Http2ResponseHandler() { ... });
 * </pre>
 *
 * <h2>Modes</h2>
 * <ul>
 * <li><b>Multi-connection</b>:
 * {@link #connect(String, int, Http2ClientController)} opens a connection per
 * call and returns it synchronously (the TCP connection completes
 * asynchronously; requests may be queued right away).</li>
 * <li><b>Legacy</b>: {@link #bindHandler(HeEndpointHandler)} declares the
 * handler of the primary connection opened by {@link #start()}. The handler
 * receives the {@link Http2ClientConnection} and must return an
 * {@link Http2ClientController} (which implements
 * {@link HeConnectionHandler} for this purpose).</li>
 * </ul>
 *
 * <h2>Previous state</h2>
 * <p>
 * The former implementation was a stub that threw "Not implemented yet" when
 * a connection was created; this is the first working revision.
 * </p>
 *
 * @author pc
 */
public class HTTP2_Client implements HTTP2_Endpoint, HeClient {


	private final HeClient transport;

	private final Http2Configuration configuration;

	/**
	 * legacy primary connection handler
	 */
	protected HeEndpointHandler handler;

	/**
	 * connections created by this client (closed ones are pruned lazily)
	 */
	private final List<Http2ClientConnection> connections = new CopyOnWriteArrayList<>();


	/**
	 * <p>
	 * Create the HTTP/2 client over a transport client. The HTTP/2 layer
	 * configuration is {@code configuration.http2Layer}.
	 * </p>
	 *
	 * @param transport     the transport client (SSL or plain)
	 * @param configuration the web configuration
	 */
	public HTTP2_Client(HeClient transport, HeWebConfiguration configuration) {
		super();
		this.transport = transport;
		this.configuration = configuration.http2Layer;

		/* legacy primary connection */
		transport.bindHandler(transportConnection -> createConnection(transportConnection, handler));
	}


	/**
	 * Build the HTTP/2 connection over a transport connection, ask the endpoint
	 * handler for its controller and bind it.
	 *
	 * @param transportConnection the transport connection
	 * @param endpointHandler     factory of the controller (must return an
	 *                            {@link Http2ClientController})
	 * @return the HTTP/2 connection (also the connection handler of the
	 *         transport)
	 * @throws HeException if no handler is bound or the handler returns a
	 *                     controller of the wrong type
	 */
	private Http2ClientConnection createConnection(HeConnection transportConnection, HeEndpointHandler endpointHandler) throws HeException {
		if(endpointHandler == null) {
			throw new HeException("[HTTP2_Client] No handler bound");
		}
		Http2ClientConnection connection = new Http2ClientConnection(transportConnection, transport.getName(), configuration);
		HeConnectionHandler connectionHandler = endpointHandler.createConnectionHandler(connection);
		if(!(connectionHandler instanceof Http2ClientController)) {
			throw new HeException("[HTTP2_Client] handler must return an Http2ClientController");
		}
		connection.bind((Http2ClientController) connectionHandler);
		connections.add(connection);
		return connection;
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: declare the handler of the primary connection (must
	 * return an {@link Http2ClientController}).
	 * </p>
	 */
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	/**
	 * <p>
	 * Open an HTTP/2 connection towards the given host and port, bound to the
	 * given controller. Returns synchronously; the connection completes
	 * asynchronously and the client preface/SETTINGS are sent as soon as the
	 * transport is up. Requests sent before completion are queued.
	 * </p>
	 * <p>
	 * Thread-safe.
	 * </p>
	 *
	 * @param host       the target host
	 * @param port       the target port
	 * @param controller the connection controller
	 * @return the connection
	 * @throws IOException if the transport connection cannot be initiated
	 * @throws HeException 
	 */
	public Http2ClientConnection connect(String host, int port, Http2ClientController controller) throws IOException, HeException {
		Http2ClientConnection[] capture = new Http2ClientConnection[1];
		transport.connect(host, port, transportConnection -> {
			Http2ClientConnection connection = createConnection(transportConnection, c -> controller);
			capture[0] = connection;
			return connection;
		});
		return capture[0];
	}


	/**
	 * <p>
	 * Generic form of {@link #connect(String, int, Http2ClientController)}: the
	 * endpoint handler receives the {@link Http2ClientConnection} and must
	 * return an {@link Http2ClientController}.
	 * </p>
	 * @throws HeException 
	 */
	@Override
	public HeConnection connect(String host, int port, HeEndpointHandler endpointHandler) throws IOException, HeException {
		Http2ClientConnection[] capture = new Http2ClientConnection[1];
		transport.connect(host, port, transportConnection -> {
			Http2ClientConnection connection = createConnection(transportConnection, endpointHandler);
			capture[0] = connection;
			return connection;
		});
		return capture[0];
	}


	/**
	 * Start the transport (and, in legacy mode, the primary connection).
	 */
	@Override
	public void start() throws Exception {
		startHTTP2();
		transport.start();
	}


	/**
	 * Hook for HTTP/2-level start logic (none so far).
	 */
	public void startHTTP2() throws Exception {
		/* nothing */
	}


	@Override
	public void stop(Event stopping) throws Exception {
		transport.stop(stopping);
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: request sending on the primary connection.
	 * </p>
	 */
	@Override
	public void send() {
		transport.send();
	}


	/**
	 * <p>
	 * <b>Legacy mode</b>: request receiving on the primary connection.
	 * </p>
	 */
	@Override
	public void receive() {
		transport.receive();
	}


	@Override
	public String getName() {
		return transport.getName();
	}


	/**
	 * @return the transport client
	 */
	public HeClient getTransport() {
		return transport;
	}


	/**
	 * @return a snapshot of the connections that are not closed
	 */
	public List<Http2ClientConnection> getConnections() {
		List<Http2ClientConnection> live = new ArrayList<>();
		for(Http2ClientConnection connection : connections) {
			if(connection.isClosed()) { connections.remove(connection); }
			else { live.add(connection); }
		}
		return live;
	}


	/**
	 * @return the number of connections that are not closed
	 */
	public int getConnectionCount() {
		return getConnections().size();
	}
}
