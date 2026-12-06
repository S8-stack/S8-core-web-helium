package com.s8.core.web.helium.tests.ssl;

import java.nio.ByteBuffer;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxServer;
import com.s8.core.web.helium.ssl.SslClient;
import com.s8.core.web.helium.ssl.SslServer;

public class SSL_RoundTrip02 {

	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");

		SiliconConfiguration appConfiguration = new SiliconConfiguration();

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/ssl/server_config.xml");

		//serverConfig.isRxVerbose = true;

		//SSLContext context = SSL_Module.createContext(serverConfig);
		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();


		StdRxServer rxServer = new StdRxServer(ng, serverConfig);
		SslServer server = new SslServer(rxServer, serverConfig);

		server.bindHandler(connection -> new DebugSslConnectionController(
				connection, 
				new DebugSslInboundController(connection.getInbound()) {


					@Override
					public void onReceived(ByteBuffer buffer) {
						int n = buffer.limit();
						byte[] bytes = new byte[n];
						buffer.get(bytes);

						System.out.println("[SSL_outbound (test)] "+new String(bytes));// TODO Auto-generated method stub
					}

				},
				new DebugSslOutboundController(connection.getOutbound()) {

					private int count = 0;


					@Override
					public void onSending(ByteBuffer buffer) {
						if(count<4) {
							byte[] bytes = "Hi! this is server side!!".getBytes();
							int n = Math.min(buffer.remaining(), bytes.length);
							buffer.put(bytes, 0, n);

							count++;
						}
					}


				}));


		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/ssl/client_config.xml");


		StdRxClient rxClient = new StdRxClient(ng, clientConfig) {

			@Override
			public void stop(SiEventListener onStopped) throws Exception {
			}
		};

		SslClient client = new SslClient(rxClient, clientConfig) {

			@Override
			public void stop(SiEventListener onStopped) { /* nothing */ }

		};


		client.bindHandler(connection -> new DebugSslConnectionController(connection,
				new DebugSslInboundController(connection.getInbound()) {


					public @Override void onReinitializing() {
						System.out.println("[SSL_Inbound (test)] RE-INIT requested");
					}

					@Override
					public void onReceived(ByteBuffer buffer) {
						int n = buffer.limit();
						byte[] bytes = new byte[n];
						buffer.get(bytes);
						System.out.println("[SSL_Inbound (test)] "+new String(bytes));
					}
				},
				new DebugSslOutboundController(connection.getOutbound()) {
					private int count = 0;

					@Override
					public void onSending(ByteBuffer buffer) {
						if(count < 4) {
							byte[] bytes = "Hi this is client!!".getBytes();
							int n = Math.min(buffer.remaining(), bytes.length);
							buffer.put(bytes, 0, n);
						}
						count++;		
					}


				})
			);


		// lauching sequence

		server.start();

		client.start();
		client.send();

	}

}
