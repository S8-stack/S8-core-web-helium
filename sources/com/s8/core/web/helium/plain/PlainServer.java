package com.s8.core.web.helium.plain;

import com.s8.core.arch.silicon.Event;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;


/**
 * <h1>PlainServer</h1>
 * <p>
 * Un-encrypted server layer: drop-in replacement of {@code SslServer} for
 * servers that live inside a controlled LAN (typically the target server
 * behind an HTTP/2 router). It wraps a transport server endpoint (an
 * {@code StdRxServer}) and inserts a {@link PlainConnection} between each
 * accepted transport connection and the layer above, so that HTTP/2 (which
 * expects the services of the SSL layer: receive re-arming, buffer sizing,
 * send continuity) can run directly over TCP.
 * </p>
 * <p>
 * This class is <b>new code only</b>: it does not alter the transport server
 * nor the HTTP/2 server, it merely composes them.
 * </p>
 * <p>
 * Note: unlike {@link PlainClient}, no lost-wakeup hook can be installed on
 * the transport server loop. Sends that originate on the server's own loop
 * thread (synchronous responses) are safe; sends requested by other threads
 * exactly while the loop is finishing a write may be delayed until the next
 * I/O event on that connection.
 * </p>
 *
 * @author pc
 */
public class PlainServer implements HeEndpoint {


	private final HeEndpoint rxServer;

	private final boolean isVerbose;

	private HeEndpointHandler handler;


	/**
	 * @param rxServer  the transport server endpoint
	 * @param isVerbose verbosity of this layer
	 */
	public PlainServer(HeEndpoint rxServer, boolean isVerbose) {
		super();
		this.rxServer = rxServer;
		this.isVerbose = isVerbose;

		rxServer.bindHandler(rxConnection -> {
			if(handler == null) {
				throw new HeException("[PlainServer] No handler bound");
			}
			PlainConnection connection = new PlainConnection(rxConnection, isVerbose);
			connection.bind(handler.createConnectionHandler(connection));
			return connection;
		});
	}


	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}


	@Override
	public void start() throws Exception {
		rxServer.start();
	}


	@Override
	public void stop(Event stopping) throws Exception {
		rxServer.stop(stopping);
	}


	@Override
	public String getName() {
		return rxServer.getName();
	}


	/**
	 * @return verbosity of this layer
	 */
	public boolean isVerbose() {
		return isVerbose;
	}
}
