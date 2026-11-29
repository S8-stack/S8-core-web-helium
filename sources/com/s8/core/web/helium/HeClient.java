package com.s8.core.web.helium;

import java.io.IOException;

/**
 * <h1>HeClient</h1>
 * <p>
 * Client-side counterpart of a server {@link HeEndpoint}. A client endpoint is
 * a <b>factory and host of outgoing connections</b>: it owns the resources
 * required to run connections (selector loop for the Rx layer, SSL context
 * for the SSL layer, HTTP/2 configuration for the HTTP/2 layer) and hands
 * every new connection to the layer above through the usual
 * {@link HeEndpointHandler} mechanism.
 * </p>
 *
 * <h2>Two operating modes</h2>
 * <p>
 * Historically, clients were single-connection mock-ups: {@link #bindHandler}
 * declared the handler of a <i>primary</i> connection that was automatically
 * opened by {@link #start()} towards the host/port given in the
 * {@link HeWebConfiguration}, and {@link #send()} / {@link #receive()}
 * addressed that primary connection. This <b>legacy mode</b> is preserved so
 * that existing tests keep working.
 * </p>
 * <p>
 * The <b>multi-connection mode</b>, added for production usage (HTTP/2
 * router), lets the application open as many connections as it wants through
 * {@link #connect(String, int, HeEndpointHandler)}. Each connection has its
 * own handler, and the application drives each connection through the
 * {@link HeConnection} returned, exactly as a server-side application drives
 * accepted connections.
 * </p>
 *
 * <h2>Layering</h2>
 * <p>
 * Clients are stacked like servers: an Rx client (raw TCP, NIO selector) is
 * optionally wrapped by an SSL client. Each layer implements {@link #connect}
 * by delegating to the layer below and inserting its own connection object in
 * between, so the {@link HeConnection} returned by a layer is always a
 * connection <i>of that layer</i> (e.g. an SSL connection for the SSL client).
 * The HTTP/2 client sits on top of an {@code HeClient} but is not one itself:
 * HTTP/2 connections are driven by controllers, not wrapped by a further
 * layer.
 * </p>
 *
 * @author pc
 */
public interface HeClient extends HeEndpoint {

	/**
	 * <p>
	 * <b>Legacy mode</b>: request sending on the primary connection (the one
	 * automatically opened by {@link #start()} towards the configured host and
	 * port).
	 * </p>
	 * <p>
	 * Thread-safe. Has no effect when no primary connection exists.
	 * </p>
	 */
	public void send();


	/**
	 * <p>
	 * <b>Legacy mode</b>: request receiving on the primary connection (the one
	 * automatically opened by {@link #start()} towards the configured host and
	 * port).
	 * </p>
	 * <p>
	 * Thread-safe. Has no effect when no primary connection exists.
	 * </p>
	 */
	public void receive();


	/**
	 * <p>
	 * <b>Multi-connection mode</b>: open a new outgoing connection towards the
	 * given host and port, and bind it to the connection handler produced by the
	 * supplied endpoint handler.
	 * </p>
	 * <p>
	 * The call is <b>non-blocking</b> with respect to the network: the TCP
	 * connection is initiated asynchronously and completed by the Rx selector
	 * loop. However the whole connection stack (Rx connection, intermediate
	 * layers, application handler) is created and bound <b>synchronously</b>, so
	 * that when this method returns the caller holds fully initialized objects
	 * and may immediately queue data for sending (data is flushed once the
	 * connection completes).
	 * </p>
	 * <p>
	 * The handler lambda is invoked synchronously, on the caller thread, exactly
	 * once per call: implementations typically capture the connection they create
	 * inside that lambda.
	 * </p>
	 * <p>
	 * Thread-safe: may be called from any thread, including the selector thread
	 * of another endpoint (this is what the HTTP/2 router does when it mirrors an
	 * incoming connection with an outgoing one).
	 * </p>
	 *
	 * @param host    the target host name or IP address
	 * @param port    the target TCP port
	 * @param handler the factory of the connection handler for the layer above
	 * @return the connection object <i>of this layer</i> (e.g. an SSL connection
	 *         for an SSL client)
	 * @throws IOException if the socket cannot be created or the connection
	 *                     attempt cannot be initiated
	 * @throws HeException 
	 */
	public HeConnection connect(String host, int port, HeEndpointHandler handler) throws IOException, HeException;

}
