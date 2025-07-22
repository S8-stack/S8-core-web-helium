package com.s8.stack.arch.tests.web.ssl;

import java.nio.ByteBuffer;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.ssl.SslConnectionController;
import com.s8.core.web.helium.ssl.SslClient;
import com.s8.core.web.helium.ssl.SslServer;
import com.s8.core.web.helium.ssl.in.SslInboundController;
import com.s8.core.web.helium.ssl.out.SslOutboundController;

public class SSL_RoundTrip02 {

	public static void main(String[] args) throws Exception {

		System.out.println("Starting...");
		
		SiliconConfiguration appConfiguration = new SiliconConfiguration();
		
		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/ssl/server_config.xml");
		
		//serverConfig.isRxVerbose = true;
		
		//SSLContext context = SSL_Module.createContext(serverConfig);
		SiliconEngine ng = new SiliconEngine(appConfiguration);
		ng.start();
		

		SslServer server = new SslServer(serverConfig) {

			
			public @Override SiliconEngine getSiliconEngine() { return ng; }

			@Override
			public SslConnectionController createSslController() {
				return new SslConnectionController() {
					public @Override void onBound() {  }
					public @Override void initialize() { }
					
					@Override
					public SslOutboundController getSslOutboundController() {
						return new SslOutboundController() {
							
							private int count = 0;

							protected @Override void onBound() { }
							protected @Override void initialize() { }
							
							@Override
							public void onSending(ByteBuffer buffer) {
								if(count<4) {
									byte[] bytes = "Hi! this is server side!!".getBytes();
									int n = Math.min(buffer.remaining(), bytes.length);
									buffer.put(bytes, 0, n);
									
									count++;
								}
							}
							
							
							public @Override void onReinitializing() { }
							public @Override void onHandshakingCompleted() { }
						};
					}
					
					@Override
					public SslInboundController getSslInboundController() {
						return new SslInboundController() {
							
							
							public @Override void onBound() { }
							protected @Override void initialize() { }
							
							@Override
							public void onReceived(ByteBuffer buffer) {
								int n = buffer.limit();
								byte[] bytes = new byte[n];
								buffer.get(bytes);
								
								System.out.println("[SSL_outbound (test)] "+new String(bytes));// TODO Auto-generated method stub
							}
							
							public @Override void onReinitializing() {  }
						};
					}
				};
			}
		};
		

		HeWebConfiguration clientConfig = HeWebConfiguration.loadConfig("config/ssl/client_config.xml");
		

		SslClient client = new SslClient(clientConfig) {


			@Override
			public void stop() throws Exception {
			}
			
			public @Override SiliconEngine getSiliconEngine() { return ng; }


			@Override
			protected SslConnectionController createSslController() {
				return new SslConnectionController() {
					
					public @Override void onBound() { }
					public @Override void initialize() { }
					
					@Override
					public SslOutboundController getSslOutboundController() {
						return new SslOutboundController() {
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
							
							
							public @Override void onReinitializing() { 
								System.out.println("[SSL_Outbound (test)] RE-INIT requested");		
							}
							
							public @Override void onHandshakingCompleted() {
								System.out.println("[SSL_Outbound (test)] HANDSHAKE COMPLETED");	
							}
							
							protected @Override void onBound() { }
							protected @Override void initialize() { }
						};
					}
					
					@Override
					public SslInboundController getSslInboundController() {
						return new SslInboundController() {
							
							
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
							
							
							public @Override void onBound() { }
							protected @Override void initialize() { }
						};
					}
				};
			}
		};
		
		// lauching sequence
		
		server.start();

		client.start();
		client.send();

	}

}
