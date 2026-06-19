package com.s8.core.web.helium.tests.s3l.debug2;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.arch.silicon.Event;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.std.StdS3lClient;
import com.s8.core.web.helium.s3l.std.StdS3lServer;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;


public class S3L_RepeatedRoundTrip03 {


	private final static byte[] REQUEST_HEADER = "This is a PING request: ping=".getBytes(StandardCharsets.US_ASCII);

	private final static int REQUEST_HEADER_LENGTH = REQUEST_HEADER.length;


	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");

		SiliconConfiguration appConfiguration = new SiliconConfiguration();

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/s3l/server_config.xml");

		//serverConfig.isRxVerbose = true;

		//SSLContext context = SSL_Module.createContext(serverConfig);
		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();


		StdS3lServer server = new StdS3lServer(serverConfig) {

			private final ConcurrentLinkedQueue<Integer> queue = new ConcurrentLinkedQueue<Integer>();


			public @Override SiliconEngine getSiliconEngine() { return ng; }

			@Override
			public SslConnectionHandler createS3lHandler(SslConnection connection) {
				return new DebugS3lConnectionHandler(
						connection, 
						new SslInboundHandler(connection.getInbound()) {


							@Override
							public void onReceived(ByteBuffer buffer) {
								while(buffer.remaining() >= REQUEST_HEADER_LENGTH + 4) {
									byte[] bytes = new byte[REQUEST_HEADER_LENGTH];
									buffer.get(bytes);
									int pingNumber = buffer.getInt();
									System.out.println("[server-side S3lInbound (test)] received: "+new String(bytes)+" "+pingNumber);
									queue.add(pingNumber);
									connection.send();
								}
							}

							@Override
							public void onReinitializing() {
							}

						},
						new SslOutboundHandler(connection.getOutbound()) {

							@Override
							public void onSending(ByteBuffer buffer) {
								while(!queue.isEmpty()) {
									int pingNumber = queue.poll();
									buffer.put(REQUEST_HEADER);
									buffer.putInt(pingNumber);
								}
							}

							@Override
							public void onHandshakingCompleted() {
							}

							@Override
							public void onReinitializing() {
							}
						});
			}
		};


		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/s3l/client_config.xml");


		StdS3lClient client = new StdS3lClient(clientConfig) {

			private volatile int pingNumber = 0;

			private int maxPingNumber = 27800;
			
			private final ConcurrentLinkedQueue<Integer> queue = new ConcurrentLinkedQueue<Integer>();
			
			@Override
			public void stop(Event stopping) { /* nothing */ }


			public @Override SiliconEngine getSiliconEngine() { return ng; }


			@Override
			public SslConnectionHandler createS3lHandler(S3lConnection connection) {
				return new DebugS3lConnectionHandler(
						connection,
						new SslInboundHandler(connection.getInbound()) {


							@Override
							public void onReceived(ByteBuffer buffer) {
								while(buffer.remaining() >= REQUEST_HEADER_LENGTH + 4) {
									byte[] bytes = new byte[REQUEST_HEADER_LENGTH];
									buffer.get(bytes);
									int value = buffer.getInt();
									if(value != queue.poll()) { System.err.print("Ping number mismatch"); }
									System.out.println("[client-side S3lInbound (test)] received: "+new String(bytes)+" "+value);	
								}
								send();
								
							}

							@Override
							public void onReinitializing() {
								
							}
						},
						new SslOutboundHandler(connection.getOutbound()) {

							@Override
							public void onSending(ByteBuffer buffer) {
								while(pingNumber < maxPingNumber) {
									buffer.put(REQUEST_HEADER);
									buffer.putInt(pingNumber);
									queue.add(pingNumber);
									System.out.println("[client-side S3lOutbound (test)] sending: "+new String(REQUEST_HEADER)+" "+pingNumber);
									pingNumber++;	
								}
							}

							@Override
							public void onHandshakingCompleted() {
								// TODO Auto-generated method stub
								
							}

							@Override
							public void onReinitializing() {
								// TODO Auto-generated method stub
								
							}

						});
			}
		};

		// lauching sequence

		server.start();

		client.start();
		client.send();
	}

}
