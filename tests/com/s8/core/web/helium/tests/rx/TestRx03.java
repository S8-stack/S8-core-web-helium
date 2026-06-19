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

public class TestRx03 {

	public static void main(String[] args) throws Exception {

		SiliconConfiguration appConfig = new SiliconConfiguration();

		SiliconEngine ng = new SiliconEngine(appConfig);
		ng.start();

		HeWebConfiguration serverConfig = new HeWebConfiguration();
		serverConfig.port = 1336;

		StdRxServer server = new StdRxServer(serverConfig) {

			@Override
			public SiliconEngine getSiliconEngine() {
				return ng;
			}

			@Override
			public RxConnectionHandler createRxController(RxConnection connection) {

				return new DebugRxConnectionController(
						connection,

						new DebugRxInboundController(connection.getInbound()) {

							@Override
							public void onReceived(int nBytes) {
								byte[] bytes = rxInbound.readNetworkBuffer();
								System.out.println("Server > "+new String(bytes));
								rxInbound.receive(); // always reading
							}
						},
						new DebugRxOutboundController(connection.getOutbound()) {

							@Override
							public void onPreSending() throws IOException {
								// TODO Auto-generated method stub

							}
						});

			}
		};


		server.start();


		HeWebConfiguration clientConfig = new HeWebConfiguration();
		clientConfig.port = 1336;
		clientConfig.host = "localhost";

		TestClient client = new TestClient(ng, clientConfig);
		client.start();
		while(true) {
			Thread.sleep(500);
			client.fireDemoBytes();
		}
	}


	private static class TestClient extends StdRxClient {

		private final SiliconEngine ng;

		private Queue<byte[]> queue;

		private byte[] bytes;

		private int index = 0;

		public TestClient(SiliconEngine ng, HeWebConfiguration config) {
			super(config);
			this.ng = ng;
			queue = new ConcurrentLinkedQueue<byte[]>();
		}

		public void fireDemoBytes() {
			byte[] bytes = "Hi this is the client speaking now!!!zeoinzoicnpioz".getBytes();
			queue.add(bytes);
			send();
		}


		private void pullDemoBytes() {
			bytes = queue.poll();
			index = 0;
		}


		public @Override SiliconEngine getSiliconEngine() { return ng; }

		@Override
		public RxConnectionHandler createRxController(RxConnection connection) {
			return new DebugRxConnectionController(
					connection,
					new DebugRxInboundController(connection.getInbound()) {

						@Override
						public void onReceived(int nBytes) throws IOException {
							// TODO Auto-generated method stub

						}
					},
					new DebugRxOutboundController(connection.getOutbound()) {

						@Override
						public void onPreSending() {
							if(bytes==null) {
								pullDemoBytes();
							}

							if(bytes!=null) {

								rxOutbound.writeNetworkBuffer(bytes);
								if(index==bytes.length) {
									pullDemoBytes();
								}

								send(); // keep writing until all bytes written
							}
						}
					});

		}


		@Override
		public void stop(Event stopping) { /* nothing */ }

	}

}
