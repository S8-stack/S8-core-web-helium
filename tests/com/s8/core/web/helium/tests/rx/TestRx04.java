package com.s8.core.web.helium.tests.rx;

import java.io.IOException;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.arch.silicon.Event;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxServer;

public class TestRx04 {

	public static void main(String[] args) throws Exception {

		HeWebConfiguration webConfig = new HeWebConfiguration();
		webConfig.port = 1336;

		SiliconConfiguration appConfig = new SiliconConfiguration();

		SiliconEngine ng = new SiliconEngine(appConfig);
		ng.start();

		StdRxServer server = new StdRxServer(webConfig) {

			@Override
			public SiliconEngine getSiliconEngine() {
				return ng;
			}

			@Override
			public RxConnectionHandler createRxController(RxConnection connection) {
				return new DebugRxConnectionController(connection,
						new DebugRxInboundController(connection.getInbound()) {


					@Override
					public void onReceived(int nBytes) {
						byte[] bytes = rxInbound.readNetworkBuffer();
						System.out.println("Server > " + new String(bytes));
						rxInbound.receive(); // always reading
					}
				}, new DebugRxOutboundController(connection.getOutbound()) {

					@Override
					public void onPreSending() throws IOException {
						// TODO Auto-generated method stub

					}
				});
			}
		};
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

		public final SiliconEngine ng;
		private String name;

		private Queue<byte[]> queue;

		private byte[] bytes;

		public TestClient(SiliconEngine ng, HeWebConfiguration config, String name) {
			super(config);
			this.ng = ng;
			this.name = name;
			queue = new ConcurrentLinkedQueue<byte[]>();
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
		public RxConnectionHandler createRxController(RxConnection connection){
			return new DebugRxConnectionController(connection,
					new DebugRxInboundController(connection.getInbound()) {

				@Override
				public void onReceived(int nBytes) throws IOException {
					// TODO Auto-generated method stub

				}
			},
					new DebugRxOutboundController(connection.getOutbound()) {

				@Override
				public void onPreSending() throws IOException {
					if (bytes == null) {
						pull();
					}

					if (bytes != null) {
						rxOutbound.writeNetworkBuffer(bytes);
						pull();

						send(); // keep writing until all bytes written
					}
				}
			});

		}

		@Override
		public void stop(Event stopping) { /* nothing */ }


		@Override
		public SiliconEngine getSiliconEngine() {
			return ng;
		}
	}

}
