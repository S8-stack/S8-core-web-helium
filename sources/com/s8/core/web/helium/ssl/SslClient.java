package com.s8.core.web.helium.ssl;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.ssl.std.StdSslConnection;


/**
 * <h1>SslClient</h1>
 * <p>
 * Client-side SSL/TLS layer. It wraps a transport client (an Rx client) and
 * inserts a {@link StdSslConnection} (client mode) between each transport
 * connection and the handler of the layer above.
 * </p>
 *
 * <h2>Modes</h2>
 * <ul>
 * <li><b>Legacy mode</b>: {@link #bindHandler} declares the handler of the
 * primary connection that the transport client opens on {@link #start()};
 * {@link #send()} / {@link #receive()} address that primary connection.</li>
 * <li><b>Multi-connection mode</b>:
 * {@link #connect(String, int, HeEndpointHandler)} opens a new encrypted
 * connection; the returned {@link HeConnection} is the SSL connection.</li>
 * </ul>
 *
 * <h2>Fix carried by this revision</h2>
 * <p>
 * The legacy handler used to bind the upper layer with the <i>Rx</i>
 * connection instead of the <i>SSL</i> connection
 * ({@code handler.createConnectionHandler(connection)} where
 * {@code connection} was the rx connection). Upper layers then read and wrote
 * raw network buffers and bypassed encryption. Both modes now hand the SSL
 * connection to the upper layer, as the server does.
 * </p>
 *
 * @author pc
 */
public class SslClient implements SslEndpoint, HeClient {


	private final HeClient rxClient;

	private SSLContext ssl_context;

	private final SslConfiguration sslProperties;

	private HeEndpointHandler handler;


	/**
	 * <p>
	 * Create the SSL client over the given transport client. The SSL context is
	 * built from {@code configuration.sslLayer} (keystore, protocol). In legacy
	 * mode the transport client is bound to a handler that wraps its primary
	 * connection into an SSL connection.
	 * </p>
	 *
	 * @param client        the transport (Rx) client
	 * @param configuration the web configuration carrying the SSL layer settings
	 * @throws KeyManagementException, UnrecoverableKeyException,
	 *                                 NoSuchAlgorithmException,
	 *                                 CertificateException,
	 *                                 FileNotFoundException, KeyStoreException,
	 *                                 IOException if the SSL context cannot be
	 *                                 created from the keystore
	 */
	public SslClient(HeClient client, HeWebConfiguration configuration) throws
	KeyManagementException,
	UnrecoverableKeyException,
	NoSuchAlgorithmException,
	CertificateException,
	FileNotFoundException,
	KeyStoreException,
	IOException {
		super();

		this.rxClient = client;
		this.sslProperties = configuration.sslLayer;

		/* legacy primary connection: wrap into SSL and hand the SSL connection to the upper layer */
		this.rxClient.bindHandler(rxConnection -> createSslConnection(rxConnection, handler));

		initialize(configuration.sslLayer);
	}


	/**
	 * Create the SSL context.
	 *
	 * @param properties the SSL layer configuration
	 */
	private void initialize(SslConfiguration properties) throws
	KeyManagementException,
	UnrecoverableKeyException,
	NoSuchAlgorithmException,
	CertificateException,
	FileNotFoundException,
	KeyStoreException,
	IOException
	{
		ssl_context = SslModule.createContext(properties);
	}


	/**
	 * <p>
	 * Build the client-side SSL connection over a transport connection and bind
	 * it to the connection handler produced by {@code upperHandler}.
	 * </p>
	 * <p>
	 * Called on the thread that opens the connection (caller of {@link #connect}
	 * or of the transport's {@code start()}).
	 * </p>
	 *
	 * @param rxConnection the transport connection
	 * @param upperHandler the factory of the connection handler of the layer
	 *                     above (receives the SSL connection)
	 * @return the SSL connection, which is also the connection handler of the
	 *         transport connection
	 * @throws HeException if the upper layer fails to create its handler
	 */
	private StdSslConnection createSslConnection(HeConnection rxConnection, HeEndpointHandler upperHandler) throws HeException {
		if(upperHandler == null) {
			throw new HeException("[SslClient] No handler bound");
		}
		boolean isVerbose = sslProperties.isVerbose;
		SSLEngine engine = SslModule.createEngine(ssl_context, sslProperties, false, isVerbose);
		StdSslConnection sslConnection = new StdSslConnection(rxConnection, engine, false, sslProperties.ssl_outboundPacketSize, isVerbose);
		sslConnection.bind(upperHandler.createConnectionHandler(sslConnection));
		return sslConnection;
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
	 * <p>
	 * Open a new encrypted connection (see {@link HeClient#connect}). The
	 * transport connection is opened by the transport client, wrapped into an
	 * SSL connection in client mode, and the SSL connection is handed to the
	 * upper layer. The handshake starts as soon as the transport connection
	 * completes and the first send is requested (the HTTP/2 layer does so by
	 * sending its preface; other layers may call
	 * {@link HeConnection#send()}).
	 * </p>
	 *
	 * @return the SSL connection
	 * @throws HeException 
	 */
	@Override
	public HeConnection connect(String host, int port, HeEndpointHandler upperHandler) throws IOException, HeException {
		StdSslConnection[] capture = new StdSslConnection[1];
		rxClient.connect(host, port, rxConnection -> {
			StdSslConnection sslConnection = createSslConnection(rxConnection, upperHandler);
			capture[0] = sslConnection;
			return sslConnection;
		});
		StdSslConnection sslConnection = capture[0];
		/* client side: kick the handshake (ClientHello) once the transport connects */
		sslConnection.start();
		return sslConnection;
	}


	/**
	 * Start the transport client (and, in legacy mode, its primary connection).
	 */
	@Override
	public void start() throws Exception {
		startSSL();
		rxClient.start();
	}


	/**
	 * Hook for SSL-level start logic (none so far).
	 */
	public void startSSL() throws Exception {
		// start lower level
	}


	@Override
	public SSLContext getSSLContext() {
		return ssl_context;
	}


	@Override
	public void stop(SiEventListener onStopped) throws Exception {
		rxClient.stop(onStopped);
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
	 * @return the transport client this SSL client is built on
	 */
	public HeClient getTransportClient() {
		return rxClient;
	}
}
