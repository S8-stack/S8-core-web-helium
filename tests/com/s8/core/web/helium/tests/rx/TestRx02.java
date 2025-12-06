package com.s8.core.web.helium.tests.rx;

import java.io.IOException;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionController;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxServer;

public class TestRx02 {

	public static void main(String[] args) throws Exception {


		SiliconConfiguration appConfig = new SiliconConfiguration();

		HeWebConfiguration webConfig = new HeWebConfiguration();
		webConfig.rxLayer.isVerbose = true;
		webConfig.port = 1336;

		SiliconEngine ng = new SiliconEngine(appConfig);

		ng.start();

		StdRxServer server = new StdRxServer(webConfig) {

			public @Override SiliconEngine getSiliconEngine() { return ng; }

			@Override
			public RxConnectionController createRxController(RxConnection connection) {
				return new DebugRxConnectionController(connection, 
						new DebugRxInboundController(connection.getInbound()){

					@Override
					public void onReceived(int nBytes) throws IOException {

						byte[] bytes = inbound.readNetworkBuffer();
						System.out.println("Server > "+new String(bytes));

						inbound.receive(); // always reading
					}
				},
						new DebugRxOutboundController(connection.getOutbound()) {

					@Override
					public void onPreSending() throws IOException {

					}
				});
			}
		};


		HeWebConfiguration clientConfig = new HeWebConfiguration();

		clientConfig.port=1336;
		clientConfig.host="localhost";





		StdRxClient client = new StdRxClient(clientConfig) {

			public @Override SiliconEngine getSiliconEngine() { return ng; }

			private byte[] bytes = "Hi this is the client speaking now!!!zeoinzoicnpioz".getBytes();


			@Override
			public RxConnectionController createRxController(RxConnection connection) {


				return new DebugRxConnectionController(connection, 
						new DebugRxInboundController(connection.getInbound()) {
					public @Override void onReceived(int nBytes) throws IOException { }

				},
						new DebugRxOutboundController(connection.getOutbound()) {
					public @Override void onRemotelyClosed() { /* ... */ }

					public @Override void onPreSending() throws IOException {
						outbound.writeNetworkBuffer(bytes);
						connection.send();
					}
				});
			}


			@Override
			public void stop() {
			}

		};



		server.start();

		client.start();

		Thread.sleep(2000);
		client.send();



	}

}
