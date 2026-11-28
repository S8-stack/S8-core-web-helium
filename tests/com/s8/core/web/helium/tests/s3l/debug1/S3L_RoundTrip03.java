package com.s8.core.web.helium.tests.s3l.debug1;

import com.s8.core.arch.silicon.Event;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.std.StdRxServer;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.std.StdS3lClient;
import com.s8.core.web.helium.s3l.std.StdS3lServer;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;

public class S3L_RoundTrip03 {

	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");

		SiliconConfiguration appConfiguration = new SiliconConfiguration();

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/s3l/server_config.xml");

		//serverConfig.isRxVerbose = true;

		//SSLContext context = SSL_Module.createContext(serverConfig);
		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();
		byte[] requestBytes = "Hi this is client!".getBytes();
		byte[] responseBytes = "Hello back from server side!".getBytes();

		StdRxServer rxServer = new StdRxServer(ng, serverConfig);
		
		StdS3lServer server = new StdS3lServer(rxServer, serverConfig);
		server.bindHandler(new HeEndpointHandler() {
			
			@Override
			public HeConnectionHandler createConnectionHandler(HeConnection connection) throws HeException {
					return new DebugS3lConnectionHandler(connection) {
						
						public void onMessageReceived(byte[] bytes) {
							System.out.println("[server-side S3lInbound (test)] received:\n"+new String(bytes));

							if(areByteArraysEqual(requestBytes, bytes)) {
								pushMessage(responseBytes);
								connection.send();
							}
						}

						
					};
				
			}
		});


		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/s3l/client_config.xml");


		StdS3lClient client = new StdS3lClient(clientConfig) {


			@Override
			public void stop(Event stopping) { /* nothing */ }


			public @Override SiliconEngine getSiliconEngine() { return ng; }


			@Override
			public SslConnectionHandler createS3lHandler(S3lConnection connection) {
				DebugS3lConnectionHandler ch = new DebugS3lConnectionHandler(connection) {

					@Override
					public void onMessageReceived(byte[] bytes) {
						System.out.println("[client-side S3lInbound (test)] received:\n"+new String(bytes));

						if(areByteArraysEqual(responseBytes, bytes)) {
							System.out.println("Successful response from server side");
						}
					}
					
				};
				
				ch.pushMessage(requestBytes);
				
				return ch;
			}
		};

		// lauching sequence

		server.start();

		client.start();
		client.send();
	}



	/**
	 * 
	 * @param left
	 * @param right
	 * @return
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
