package com.s8.core.web.helium.tests.http2.demo;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Server;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;
import com.s8.core.web.helium.rx.std.StdRxServer;
import com.s8.core.web.helium.ssl.SslServer;

public class Http2DemoServer {

	public static void main(String[] args) throws Exception {


		SiliconEngine siliconEngine = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		siliconEngine.start();


		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/http2/server_config.xml");


		StdRxServer rxServer = new StdRxServer(siliconEngine, serverConfig);
		SslServer sslServer = new SslServer(rxServer, serverConfig);
		
		HTTP2_Server server = new HTTP2_Server(sslServer, serverConfig) {

			@Override
			public StdHttp2ConnectionController createHttp2Controller() {
				return new StdHttp2ConnectionController() {

					/**
					 * The client connection was interrupted and closed by the
					 * transport: nothing to release on this side, just log it.
					 */
					@Override
					public void onInterrupted(HeEvent event) {
						System.out.println("[Http2DemoServer] connection interrupted: " + event);
					}

					@Override
					public void onMessageReceived(Http2Request request) {

						String page = "<!DOCTYPE html>\n"
								+ "<html>\n"
								+ "<head>\n"
								+ "    <title>Hello World</title>\n"
								+ "</head>\n"
								+ "<body>\n"
								+ "    <h1>Hello World!</h1>\n"
								+ "</body>\n"
								+ "</html>";

						byte[] bytes = page.getBytes();

						Http2Response response = request.respond();


						response.appendHeader(Http2HeaderField.STATUS, "200");
						response.appendHeader(Http2HeaderField.CONTENT_TYPE, "text/html");
						response.appendHeader(Http2HeaderField.CONTENT_LENGTH, Integer.toString(bytes.length));

						response.appendDataFragment(new LinkedBytes(bytes));



						response.send();



						System.out.println("[Demo server] : " + request);
					}

					@Override
					public void onBound() {
						// TODO Auto-generated method stub

					}

					@Override
					public void initialize() {
						// TODO Auto-generated method stub

					}
				};
			}
		};

		server.start();


	}

}
