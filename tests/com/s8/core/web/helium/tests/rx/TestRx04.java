package com.s8.core.web.helium.tests.rx;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxServer;

public class TestRx04 {

	public static void main(String[] args) throws Exception {

		HeWebConfiguration webConfig = new HeWebConfiguration();
		webConfig.port = 1336;

		SiliconConfiguration appConfig = new SiliconConfiguration();

		SiliconEngine ng = new SiliconEngine(appConfig);
		ng.start();

		StdRxServer server = new StdRxServer(ng, webConfig);
		
		
		server.bindHandler(connection -> new DebugRxConnectionController(connection,
					new DebugRxInboundController(connection.getInbound()) {


				@Override
				public void onReceived(ByteBuffer buffer) {
					byte[] bytes = readNetworkBuffer();
					System.out.println("Server > " + new String(bytes));
					inbound.receive(); // always reading
				}
			}, 
					new DebugRxOutboundController(connection.getOutbound()) {

				@Override
				public void onSending(ByteBuffer buffer) {
					// TODO Auto-generated method stub

				}
			}));
		server.start();

		int nClients = 8;
		TestClient[] clients = new TestClient[nClients];
		for (int i = 0; i < nClients; i++) {

			HeWebConfiguration clientConfig = new HeWebConfiguration();
			clientConfig.port = 1336;
			clientConfig.host = "localhost";

			TestClient client = new TestClient(ng, clientConfig, "client" + i);
			client.start();
			clients[i] = client;
		}

		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				while (true) {
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					System.out.println(" ---> fire");
					for (TestClient client : clients) {
						client.fire();
					}
				}
			}
		});
		thread.start();

	}

	private static class TestClient extends StdRxClient {

		private String name;

		private Queue<byte[]> queue;

		private byte[] bytes;

		public TestClient(SiliconEngine ng, HeWebConfiguration config, String name) throws IOException {
			super(ng, config);
			this.name = name;
			queue = new ConcurrentLinkedQueue<byte[]>();
			
			
			bindHandler(connection -> new DebugRxConnectionController(connection,
					new DebugRxInboundController(connection.getInbound()) {
		
						@Override
						public void onReceived(ByteBuffer buffer) {
							// TODO Auto-generated method stub
		
						}
					},
					new DebugRxOutboundController(connection.getOutbound()) {
		
						@Override
						public void onSending(ByteBuffer buffer) {
							if (bytes == null) {
								pull();
							}
		
							if (bytes != null) {
								writeNetworkBuffer(bytes);
								pull();
		
								send(); // keep writing until all bytes written
							}
						}
					})
				);
		}

		public void fire() {
			byte[] bytes = (name + "> Hi this is the client speaking now!!!gabuzomeuh-meuhç!èàç!à!").getBytes();
			queue.add(bytes);
			send();
		}

		private void pull() {
			bytes = queue.poll();
		}


		@Override
		public void stop(SiEventListener onStopped) { /* nothing */ }

	}

}
