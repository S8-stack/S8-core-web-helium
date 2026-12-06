package com.s8.core.web.helium.tests.s3l.debug2;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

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
 * <h1>S3L_RepeatedRoundTrip03</h1>
 * <p>
 * Stress round trip over the S3L layer: the client sends
 * {@value #MAX_PING_NUMBER} numbered PING messages, the server echoes each one
 * back, and the client checks that the echoes come back in order. Prints
 * "[client-side] all N pings acknowledged" at the end, and "Ping number
 * mismatch" on any out-of-order echo.
 * </p>
 * <p>
 * Each message is {@link #REQUEST_HEADER} followed by a 4-byte big-endian ping
 * number. Producers only write whole messages that fit in the buffer offered by
 * the S3L outbound, and re-request a send when some remain.
 * </p>
 */
public class S3L_RepeatedRoundTrip03 {


	private final static byte[] REQUEST_HEADER = "This is a PING request: ping=".getBytes(StandardCharsets.US_ASCII);

	private final static int REQUEST_HEADER_LENGTH = REQUEST_HEADER.length;

	private final static int MESSAGE_LENGTH = REQUEST_HEADER_LENGTH + 4;

	public final static int MAX_PING_NUMBER = 27800;


	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");

		SiliconConfiguration appConfiguration = new SiliconConfiguration();

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/s3l/server_config.xml");

		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();


		/* server: echo every ping back, per connection */
		StdS3lServer server = new StdS3lServer(new StdRxServer(ng, serverConfig), serverConfig);
		server.bindHandler(connection -> {

			ConcurrentLinkedQueue<Integer> queue = new ConcurrentLinkedQueue<Integer>();

			return new DebugS3lConnectionHandler(
					connection,
					new DebugS3lInboundHandler(connection.getInbound()) {

						@Override
						public void onReceived(ByteBuffer buffer) {
							boolean hasReceived = false;
							while(buffer.remaining() >= MESSAGE_LENGTH) {
								byte[] bytes = new byte[REQUEST_HEADER_LENGTH];
								buffer.get(bytes);
								int pingNumber = buffer.getInt();
								System.out.println("[server-side S3lInbound (test)] received: " + new String(bytes) + " " + pingNumber);
								queue.add(pingNumber);
								hasReceived = true;
							}
							if(hasReceived) { connection.send(); }
						}
					},
					new DebugS3lOutboundHandler(connection.getOutbound()) {

						@Override
						public void onSending(ByteBuffer buffer) {
							while(!queue.isEmpty() && buffer.remaining() >= MESSAGE_LENGTH) {
								int pingNumber = queue.poll();
								buffer.put(REQUEST_HEADER);
								buffer.putInt(pingNumber);
							}
							if(!queue.isEmpty()) { connection.send(); }
						}
					});
		});


		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/s3l/client_config.xml");

		/* client: S3L over an auto-connecting Rx client (primary connection opened on start) */
		StdRxClient rxClient = new StdRxClient(ng, clientConfig);

		StdS3lClient client = new StdS3lClient(rxClient, clientConfig) {

			/** next ping number to send */
			private volatile int pingNumber = 0;

			/** ping numbers sent and not yet acknowledged, in order */
			private final ConcurrentLinkedQueue<Integer> queue = new ConcurrentLinkedQueue<Integer>();

			private final AtomicInteger acknowledged = new AtomicInteger();


			/**
			 * Application handler of the (primary) S3L connection: send all pings
			 * as fast as the buffer allows, verify the echoes in order.
			 */
			@Override
			public HeConnectionHandler createS3lHandler(S3lConnection connection) {
				return new DebugS3lConnectionHandler(
						connection,
						new DebugS3lInboundHandler(connection.getInbound()) {

							@Override
							public void onReceived(ByteBuffer buffer) {
								while(buffer.remaining() >= MESSAGE_LENGTH) {
									byte[] bytes = new byte[REQUEST_HEADER_LENGTH];
									buffer.get(bytes);
									int value = buffer.getInt();
									Integer expected = queue.poll();
									if(expected == null || value != expected) {
										System.err.println("Ping number mismatch: got " + value + ", expected " + expected);
									}
									System.out.println("[client-side S3lInbound (test)] received: " + new String(bytes) + " " + value);
									if(acknowledged.incrementAndGet() == MAX_PING_NUMBER) {
										System.out.println("[client-side] all " + MAX_PING_NUMBER + " pings acknowledged");
									}
								}
							}
						},
						new DebugS3lOutboundHandler(connection.getOutbound()) {

							@Override
							public void onSending(ByteBuffer buffer) {
								while(pingNumber < MAX_PING_NUMBER && buffer.remaining() >= MESSAGE_LENGTH) {
									buffer.put(REQUEST_HEADER);
									buffer.putInt(pingNumber);
									queue.add(pingNumber);
									System.out.println("[client-side S3lOutbound (test)] sending: " + new String(REQUEST_HEADER) + " " + pingNumber);
									pingNumber++;
								}
								if(pingNumber < MAX_PING_NUMBER) { connection.send(); }
							}
						});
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
}
