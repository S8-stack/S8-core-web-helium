package com.s8.core.web.helium.tests.security;

import java.io.IOException;
import java.net.SocketTimeoutException;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http1.HTTP1_Server;
import com.s8.core.web.helium.http1.Http1Connection;
import com.s8.core.web.helium.http1.Http1ConnectionController;
import com.s8.core.web.helium.http1.headers.ContentLength;
import com.s8.core.web.helium.http1.messages.HTTP1_Request;
import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.std.StdRxServer;


/**
 * HTTP/1 server which answers 200 to all the requests.
 */
class Http1EchoServer {

	/** @return the port */
	static int start() throws Exception {
		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();
		HeWebConfiguration config = new HeWebConfiguration();
		config.port = SecurityTest.findFreePort();
		HTTP1_Server server = new HTTP1_Server(new StdRxServer(ng, config), config) {
			@Override
			public Http1Connection createRxController(HeConnection rxConnection) {
				Http1Connection http1 = super.createRxController(rxConnection);
				http1.bind(new Http1ConnectionController() {
					@Override public void initialize() { }
					@Override public void onReceivedRequest(HTTP1_Request request) {
						HTTP1_Response response = new HTTP1_Response();
						response.line.statusCode = 200;
						response.line.statusText = "OK";
						response.contentLength = new ContentLength(0);
						connection.push(response);
					}
				});
				return http1;
			}
		};
		server.start();
		return config.port;
	}


	/** A normal client must still be served. The request is cut into several segments. */
	static void checkAlive(int port, String... parts) throws IOException, InterruptedException {
		try(RawPeer peer = RawPeer.connect(port)) {
			peer.setReadTimeout(2000);
			for(String part : parts) {
				peer.write(part.getBytes());
				Thread.sleep(50);
			}
			SecurityTest.check(peer.in.read() == 'H', "no HTTP/1 response");
		}
		catch(SocketTimeoutException e) { throw new AssertionError("HTTP/1 server does not answer any more", e); }
	}
}
