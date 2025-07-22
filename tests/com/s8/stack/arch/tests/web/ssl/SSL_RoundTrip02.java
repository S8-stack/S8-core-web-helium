package com.s8.stack.arch.tests.web.ssl;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.ssl.SSLConnectionHandler;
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
			public SSLConnectionHandler createSSLConnectionHandler() {
				return new SSLConnectionHandler() {
					public @Override void onBound() {  }
					public @Override void initialize() { }
					
					@Override
					public SslOutboundController getOutboundHandler() {
						return new SslOutboundController() {
							
							private int count = 0;

							protected @Override void onBound() { }
							protected @Override void initialize() { }
							
							@Override
							public void onSending() {
								if(count<4) {
									sslOutbound.writeApplicationBuffer("Hi! this is server side!!".getBytes());
									count++;
								}
							}
							
							
							public @Override void onReinitializing() { }
							public @Override void onHandshakingCompleted() { }
						};
					}
					
					@Override
					public SslInboundController getInboundHandler() {
						return new SslInboundController() {
							
							
							public @Override void onBound() { }
							protected @Override void initialize() { }
							
							@Override
							public void onReceived() {
								byte[] bytes = inbound.readApplicationBuffer();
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
			protected SSLConnectionHandler createSSLConnectionHandler() {
				return new SSLConnectionHandler() {
					
					public @Override void onBound() { }
					public @Override void initialize() { }
					
					@Override
					public SslOutboundController getOutboundHandler() {
						return new SslOutboundController() {
							private int count = 0;
							
							@Override
							public void onSending() {
								byte[] messageBytes = "Hi this is client!!".getBytes();
								if(count < 4) {
									sslOutbound.writeApplicationBuffer(messageBytes);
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
					public SslInboundController getInboundHandler() {
						return new SslInboundController() {
							
							
							public @Override void onReinitializing() {
								System.out.println("[SSL_Inbound (test)] RE-INIT requested");
							}
							
							@Override
							public void onReceived() {
								byte[] bytes = inbound.readApplicationBuffer();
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
