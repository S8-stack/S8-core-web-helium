package com.s8.core.web.helium.http2;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.client.Http2ClientConnection;
import com.s8.core.web.helium.http2.client.Http2ClientController;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;


/**
 * <h1>HTTP2_Client</h1>
 * <p>
 * HTTP/2 client endpoint, counterpart of {@link HTTP2_Server}. It runs over an
 * {@link HeClient} transport (an {@code StdRxClient} directly for un-encrypted
 * LAN links, or an {@code SslClient} over it for encrypted links) and creates
 * one {@link Http2ClientConnection} per transport connection.
 * </p>
 *
 * <h2>HTTP/2 is the top of the stack</h2>
 * <p>
 * Like {@link StdHttp2Connection}, an {@link Http2ClientConnection} is an
 * {@code HeConnectionHandler} for the transport below but is <b>not</b> an
 * {@code HeConnection}: nothing stacks above HTTP/2. It is driven by an
 * {@link Http2ClientController} (a {@code StdHttp2ConnectionController}), the
 * way a server-side connection is driven by the controller returned by
 * {@link HTTP2_Server#createHttp2Controller()}. Consequently this class is
 * <b>not</b> an {@code HeClient}: it exposes no generic
 * {@code connect(host, port, HeEndpointHandler)} and no legacy
 * {@code send()} / {@code receive()}; connections are opened with
 * {@link #connect(String, int, Http2ClientController)} only.
 * </p>
 *
 * <h2>Usage</h2>
 * <pre>
 * StdRxClient rx = new StdRxClient(ng, config, false);   // no auto-connect
 * HTTP2_Client client = new HTTP2_Client(rx, config);
 * client.start();
 * Http2ClientConnection connection = client.connect("target", 8080, new Http2ClientController() {
 *     public void onClosed(String cause) { ... }
 * });
 * connection.send(request, new Http2ResponseHandler() { ... });
 * </pre>
 *
 * <h2>Transport requirement</h2>
 * <p>
 * The transport must <b>not</b> auto-connect a primary connection on
 * {@code start()}: the HTTP/2 client has no controller to give to a connection
 * it did not open. The transport handler bound by this class therefore rejects
 * any such connection with an {@link HeException}.
 * </p>
 *
 * @author pc
 */
public class HTTP2_Client implements HTTP2_Endpoint {


	private final HeClient transport;

	private final Http2Configuration configuration;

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
	 * @param transport     the transport client (Rx, or SSL over Rx), configured
	 *                      without auto-connect
	 * @param configuration the web configuration
	 */
	public HTTP2_Client(HeClient transport, HeWebConfiguration configuration) {
		super();
		this.transport = transport;
		this.configuration = configuration.http2Layer;

		/* a transport-initiated (auto-connect) connection has no controller: refuse it */
		transport.bindHandler(transportConnection -> {
			throw new HeException("[HTTP2_Client] connections must be opened through connect(host, port, controller); "
					+ "configure the transport without auto-connect");
		});
	}


	/**
	 * <p>
	 * Open an HTTP/2 connection towards the given host and port, driven by the
	 * given controller. The transport connection is opened by the transport
	 * client; the {@link Http2ClientConnection} is built over it and bound to the
	 * controller inside the transport's handler callback, then returned.
	 * </p>
	 * <p>
	 * Returns synchronously; the TCP connection completes asynchronously on the
	 * transport loop and the client preface/SETTINGS are sent as soon as it is
	 * up. Requests sent before completion are queued. Thread-safe.
	 * </p>
	 *
	 * @param host       the target host
	 * @param port       the target port
	 * @param controller the connection controller (notified of termination
	 *                   through {@link Http2ClientController#onClosed})
	 * @return the connection
	 * @throws IOException if the transport connection cannot be initiated
	 * @throws HeException if the transport refuses the connection
	 */
	public Http2ClientConnection connect(String host, int port, Http2ClientController controller) throws IOException, HeException {
		Http2ClientConnection[] capture = new Http2ClientConnection[1];
		transport.connect(host, port, transportConnection -> {
			Http2ClientConnection connection = new Http2ClientConnection(transportConnection, transport.getName(), configuration);
			connection.bind(controller);
			connections.add(connection);
			capture[0] = connection;
			return connection;
		});
		return capture[0];
	}


	/**
	 * Start the transport.
	 */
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


	/**
	 * Stop the transport (which closes every connection).
	 */
	public void stop(SiEventListener stopping) throws Exception {
		transport.stop(stopping);
	}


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
