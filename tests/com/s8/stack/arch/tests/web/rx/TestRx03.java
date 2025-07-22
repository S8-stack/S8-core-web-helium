package com.s8.stack.arch.tests.web.rx;

import java.io.IOException;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxClient;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxServer;
import com.s8.core.web.helium.rx.in.RxOutboundController;
import com.s8.core.web.helium.rx.out.RxInboundController;

public class TestRx03 {

	public static void main(String[] args) throws Exception {

		SiliconConfiguration appConfig = new SiliconConfiguration();

		SiliconEngine ng = new SiliconEngine(appConfig);
		ng.start();

		HeWebConfiguration serverConfig = new HeWebConfiguration();
		serverConfig.port = 1336;

		RxServer server = new RxServer(serverConfig) {

			@Override
			public SiliconEngine getSiliconEngine() {
				return ng;
			}

			@Override
			public RxConnectionHandler createRxConnectionHandler() {

				return new RxConnectionHandler_Impl01(
						new RxInboundController() {
					
					@Override
					public void onRemotelyClosed() throws IOException {
						// TODO Auto-generated method stub
						
					}
					
					@Override
					public void onReceptionFailed(IOException exception) throws IOException {
						// TODO Auto-generated method stub
						
					}
					
					@Override
					public void onReceived(int nBytes) {
						byte[] bytes = rxInbound.readNetworkBuffer();
						System.out.println("Server > "+new String(bytes));
						rxInbound.receive(); // always reading
					}

					@Override
					public void onBound() {
						// TODO Auto-generated method stub
						
					}
				},
						new RxOutboundController() {
							
							@Override
							public void onRemotelyClosed() {
								// TODO Auto-generated method stub
								
							}
							
							@Override
							public void onPreSending() throws IOException {
								// TODO Auto-generated method stub
								
							}
							
							@Override
							public void onPostSending(int nBytesWritten) throws IOException {
								// TODO Auto-generated method stub
								
							}
							
							@Override
							public void onFailed(IOException exception) {
								// TODO Auto-generated method stub
								
							}

							@Override
							public void onBound() {
								// TODO Auto-generated method stub
								
							}
						});
				};
		};
		server.start();


		HeWebConfiguration clientConfig = new HeWebConfiguration();
		clientConfig.port = 1336;
		clientConfig.host = "localhost";

		TestClient client = new TestClient(ng, clientConfig);
		client.start();
		while(true) {
			Thread.sleep(500);
			client.fire();
		}
	}


	private static class TestClient extends RxClient {

		private final SiliconEngine ng;

		private Queue<byte[]> queue;

		private byte[] bytes;

		private int index = 0;

		public TestClient(SiliconEngine ng, HeWebConfiguration config) {
			super(config);
			this.ng = ng;
			queue = new ConcurrentLinkedQueue<byte[]>();
		}

		public void fire() {
			byte[] bytes = "Hi this is the client speaking now!!!zeoinzoicnpioz".getBytes();
			queue.add(bytes);
			send();
		}


		private void pull() {
			bytes = queue.poll();
			index = 0;
		}


		public @Override SiliconEngine getSiliconEngine() { return ng; }

		@Override
		public RxConnectionHandler createRxConnectionHandler() {
			return new RxConnectionHandler_Impl01(new RxInboundController() {
				
				@Override
				public void onRemotelyClosed() throws IOException {
					// TODO Auto-generated method stub
					
				}
				
				@Override
				public void onReceptionFailed(IOException exception) throws IOException {
					// TODO Auto-generated method stub
					
				}
				
				@Override
				public void onReceived(int nBytes) throws IOException {
					// TODO Auto-generated method stub
					
				}

				@Override
				public void onBound() {
					// TODO Auto-generated method stub
					
				}
			},
			new RxOutboundController() {
				
				@Override
				public void onRemotelyClosed() {
					
				}
				
				@Override
				public void onPreSending() {
					if(bytes==null) {
						pull();
					}

					if(bytes!=null) {
						
						rxOutbound.writeNetworkBuffer(bytes);
						if(index==bytes.length) {
							pull();
						}
						
						send(); // keep writing until all bytes written
					}
				}
				
				@Override
				public void onPostSending(int nBytesWritten) throws IOException {
					// TODO Auto-generated method stub
					
				}
				
				@Override
				public void onFailed(IOException exception) {
					// TODO Auto-generated method stub
					
				}

				@Override
				public void onBound() {
					// TODO Auto-generated method stub
					
				}
			});
			
		}

		@Override
		public void stop() throws Exception {
		}
	}

}
