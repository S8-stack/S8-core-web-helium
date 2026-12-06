package com.s8.core.web.helium.tests.s3l.debug1;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxServer;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.std.StdS3lClient;
import com.s8.core.web.helium.s3l.std.StdS3lServer;


/**
 * <h1>S3L_RoundTrip03</h1>
 * <p>
 * Single request/response over the S3L layer: an {@code StdS3lServer} over an
 * {@code StdRxServer}, an {@code StdS3lClient} over an auto-connecting
 * {@code StdRxClient} (both hosted by the same {@link SiliconEngine}). The
 * client pushes one request as soon as its connection handler is created, the
 * server answers when the request matches, and the client prints
 * "Successful response from server side" when the answer matches.
 * </p>
 * <p>
 * The stacks are built the way the SSL round trip builds them: the S3L
 * endpoints wrap an Rx endpoint, and application handlers are bound through
 * {@code bindHandler} on the S3L endpoint.
 * </p>
 */
public class S3L_RoundTrip03 {

	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");

		SiliconConfiguration appConfiguration = new SiliconConfiguration();

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/s3l/server_config.xml");

		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();
		byte[] requestBytes = "Hi this is client!".getBytes();
		byte[] responseBytes = "Hello back from server side!".getBytes();

		/* server: S3L over Rx */
		StdRxServer rxServer = new StdRxServer(ng, serverConfig);
		StdS3lServer server = new StdS3lServer(rxServer, serverConfig);
		server.bindHandler(connection -> new DebugS3lConnectionHandler(connection) {

			@Override
			public void onMessageReceived(byte[] bytes) {
				System.out.println("[server-side S3lInbound (test)] received:\n" + new String(bytes));
				if(areByteArraysEqual(requestBytes, bytes)) {
					pushMessage(responseBytes);
				}
			}
		});


		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/s3l/client_config.xml");

		/* client: S3L over an auto-connecting Rx client (primary connection opened on start) */
		StdRxClient rxClient = new StdRxClient(ng, clientConfig);

		StdS3lClient client = new StdS3lClient(rxClient, clientConfig) {

			/**
			 * Application handler of the (primary) S3L connection: push the
			 * request right away, check the response.
			 */
			@Override
			public HeConnectionHandler createS3lHandler(S3lConnection connection) {
				DebugS3lConnectionHandler ch = new DebugS3lConnectionHandler(connection) {

					@Override
					public void onMessageReceived(byte[] bytes) {
						System.out.println("[client-side S3lInbound (test)] received:\n" + new String(bytes));
						if(areByteArraysEqual(responseBytes, bytes)) {
							System.out.println("Successful response from server side");
						}
					}
				};
				ch.pushMessage(requestBytes);
				return ch;
			}

			@Override
			public void stop(SiEventListener onStopped) throws Exception { rxClient.stop(onStopped); }

			@Override
			public String getName() { return rxClient.getName(); }

			@Override
			public void send() { rxClient.send(); }

			@Override
			public void receive() { rxClient.receive(); }
		};

		/* route the S3L connection created by the transport to createS3lHandler */
		client.bindHandler(connection -> client.createS3lHandler((S3lConnection) connection));

		// launching sequence
		server.start();

		client.start();
		client.send();
	}


	/**
	 * @return true if both arrays are null or have the same content
	 */
	public static boolean areByteArraysEqual(byte[] left, byte[] right) {
		if(left == null && right == null) { return true; }
		else if(left != null && right == null) { return false; }
		else if(left == null && right != null) { return false; }
		else {
			int n = left.length;
			if(right.length != n) { return false; }
			for(int i=0; i<n; i++) { if(left[i] != right[i]) { return false; } }
			return true;
		}
	}
}
