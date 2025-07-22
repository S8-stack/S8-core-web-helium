package com.s8.stack.arch.tests.web.rx;

import java.io.IOException;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxClient;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxServer;
import com.s8.core.web.helium.rx.in.RxOutboundController;
import com.s8.core.web.helium.rx.out.RxInboundController;

public class TestRx02 {

	public static void main(String[] args) throws Exception {


		SiliconConfiguration appConfig = new SiliconConfiguration();

		HeWebConfiguration webConfig = new HeWebConfiguration();
		webConfig.rxLayer.isVerbose = true;
		webConfig.port = 1336;

		SiliconEngine ng = new SiliconEngine(appConfig);

		ng.start();

		RxServer server = new RxServer(webConfig) {

			public @Override SiliconEngine getSiliconEngine() { return ng; }

			@Override
			public RxConnectionHandler createRxConnectionHandler() {
				
				return new RxConnectionHandler_Impl01(
						new RxInboundController(){
							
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
				
			
			}
		};

	HeWebConfiguration clientConfig = new HeWebConfiguration();

	clientConfig.port=1336;
	clientConfig.host="localhost";
	
	
	

	
	RxClient client = new RxClient(clientConfig) {

			public @Override SiliconEngine getSiliconEngine() { return ng; }

			private byte[] bytes = "Hi this is the client speaking now!!!zeoinzoicnpioz".getBytes();


			@Override
			public RxConnectionHandler createRxConnectionHandler() {
				return new RxConnectionHandler_Impl01(
						new RxInboundController() {
							
							@Override
							public void onRemotelyClosed() throws IOException {
							}
							
							@Override
							public void onReceptionFailed(IOException exception) throws IOException {
							}
							
							@Override
							public void onReceived(int nBytes) throws IOException {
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
							public void onPreSending() throws IOException {
								rxOutbound.writeNetworkBuffer(bytes);
								send();
							}
							
							@Override
							public void onPostSending(int nBytesWritten) throws IOException {
							}
							
							@Override
							public void onFailed(IOException exception) {
							}

							@Override
							public void onBound() {
								// TODO Auto-generated method stub
								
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
