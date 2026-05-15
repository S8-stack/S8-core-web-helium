package com.s8.core.web.helium.tests.s3l;

import java.nio.ByteBuffer;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lConnectionHandler;
import com.s8.core.web.helium.s3l.std.StdS3lClient;
import com.s8.core.web.helium.s3l.std.StdS3lServer;
import com.s8.core.web.helium.tests.s3l.debug1.DebugS3lConnectionHandler;
import com.s8.core.web.helium.tests.s3l.debug2.DebugS3lInboundHandler;
import com.s8.core.web.helium.tests.s3l.debug2.DebugS3lOutboundHandler;

public class S3L_RoundTrip02 {

	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");

		SiliconConfiguration appConfiguration = new SiliconConfiguration();

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/s3l/server_config.xml");

		//serverConfig.isRxVerbose = true;

		//SSLContext context = SSL_Module.createContext(serverConfig);
		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();


		StdS3lServer server = new StdS3lServer(serverConfig) {


			public @Override SiliconEngine getSiliconEngine() { return ng; }

			@Override
			public S3lConnectionHandler createS3lHandler(S3lConnection connection) {
				return new DebugS3lConnectionHandler(
						connection, 
						new DebugS3lInboundHandler(connection.getS3lInbound()) {


							@Override
							public void onReceived(ByteBuffer buffer) {
								int n = buffer.limit();
								byte[] bytes = new byte[n];
								buffer.get(bytes);

								System.out.println("[server-side S3lInbound (test)] received:\n"+new String(bytes));// TODO Auto-generated method stub
								
								connection.send();
							}


						},
						new DebugS3lOutboundHandler(connection.getS3lOutbound()) {

							private int count = 0;


							@Override
							public void onSending(ByteBuffer buffer) {
								if(count<4) {
									byte[] bytes = "Hi! this is server side!!\n".getBytes();
									int n = Math.min(buffer.remaining(), bytes.length);
									buffer.put(bytes, 0, n);

									count++;
								}
							}
						});
			}
		};


		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/s3l/client_config.xml");


		StdS3lClient client = new StdS3lClient(clientConfig) {


			@Override
			public void stop() throws Exception {
			}

			public @Override SiliconEngine getSiliconEngine() { return ng; }


			@Override
			public S3lConnectionHandler createS3lHandler(S3lConnection connection) {
				return new DebugS3lConnectionHandler(
						connection,
						new DebugS3lInboundHandler(connection.getS3lInbound()) {


							@Override
							public void onReceived(ByteBuffer buffer) {
								int n = buffer.limit();
								byte[] bytes = new byte[n];
								buffer.get(bytes);
								System.out.println("[client-side S3lInbound (test)] received:\n"+new String(bytes));
							}
						},
						new DebugS3lOutboundHandler(connection.getS3lOutbound()) {
							private int count = 0;

							@Override
							public void onSending(ByteBuffer buffer) {
								if(count < 4) {
									byte[] bytes = "Hi this is client!!\n".getBytes();
									int n = Math.min(buffer.remaining(), bytes.length);
									buffer.put(bytes, 0, n);
								}
								count++;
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
