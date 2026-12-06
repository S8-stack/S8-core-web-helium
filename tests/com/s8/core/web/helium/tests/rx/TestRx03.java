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

public class TestRx03 {

	public static void main(String[] args) throws Exception {

		SiliconConfiguration appConfig = new SiliconConfiguration();

		SiliconEngine ng = new SiliconEngine(appConfig);
		ng.start();

		HeWebConfiguration serverConfig = new HeWebConfiguration();
		serverConfig.port = 1336;

		StdRxServer server = new StdRxServer(ng, serverConfig);
		
		server.bindHandler(connection -> new DebugRxConnectionController(
				connection,

				new DebugRxInboundController(connection.getInbound()) {

					@Override
					public void onReceived(ByteBuffer buffer) {
						byte[] bytes = readNetworkBuffer();
						System.out.println("Server > "+new String(bytes));
						inbound.receive(); // always reading
					}
				},
				new DebugRxOutboundController(connection.getOutbound()) {

					@Override
					public void onSending(ByteBuffer buffer)  {
						// TODO Auto-generated method stub

					}
				}));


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

		private Queue<byte[]> queue;

		private byte[] bytes;

		private int index = 0;

		public TestClient(SiliconEngine ng, HeWebConfiguration config) throws IOException {
			super(ng, config);
			queue = new ConcurrentLinkedQueue<byte[]>();
			
			this.bindHandler(connection -> new DebugRxConnectionController(
					connection,
					new DebugRxInboundController(connection.getInbound()) {

						@Override
						public void onReceived(ByteBuffer buffer) {
							// TODO Auto-generated method stub

						}
					},
					new DebugRxOutboundController(connection.getOutbound()) {

						@Override
						public void onSending(ByteBuffer buffer) {
							if(bytes==null) {
								pullDemoBytes();
							}

							if(bytes!=null) {

								writeNetworkBuffer(bytes);
								if(index==bytes.length) {
									pullDemoBytes();
								}

								send(); // keep writing until all bytes written
							}
						}
					}));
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

		public @Override void stop(SiEventListener stopping) { /* nothing */ }

	}

}
