package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.get;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Server;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;
import com.s8.core.web.helium.rx.std.StdRxServer;
import com.s8.core.web.helium.s3l.std.StdS3lServer;
import com.s8.core.web.helium.ssl.SslServer;


/**
 * HTTP/2 server which answers each request with the size of its body, and the value
 * of its header x-test. Requests for /never are not answered, and those for
 * /large are answered with {@link #LARGE_RESPONSE_SIZE} more bytes.
 */
class EchoServer {

	/** below the initial window of a client (65535) */
	final static int LARGE_RESPONSE_SIZE = 50000;

	final int port = SecurityTest.findFreePort();
	final AtomicInteger requestCount = new AtomicInteger();
	final HTTP2_Server server;

	/** body of the last request */
	volatile byte[] lastBody;

	EchoServer() throws Exception {
		this("plain");
	}

	/** @param transport plain, tls or s3l */
	EchoServer(String transport) throws Exception {
		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();
		HeWebConfiguration config = transport.equals("tls") ?
				HeWebConfiguration.loadConfig("config/http2/server_config.xml") : new HeWebConfiguration();
		config.http2Layer.isHTTP2Verbose = false;
		config.port = port;
		SecurityTest.setLimits(config);
		HeEndpoint endpoint = new StdRxServer(ng, config);
		if(transport.equals("tls")) { endpoint = new SslServer(endpoint, config); }
		if(transport.equals("s3l")) {
			config.s3lLayer.setInitialKey("0123456789abcdef0123456789abcdef");
			endpoint = new StdS3lServer(endpoint, config);
		}
		server = new HTTP2_Server(endpoint, config) {
			@Override
			public StdHttp2ConnectionController createHttp2Controller() {
				return new StdHttp2ConnectionController() {
					@Override public void onBound() { }
					@Override public void initialize() { }
					@Override public void onClosed(HeEvent event) { }
					@Override public void onMessageReceived(Http2Request request) { respond(request); }
				};
			}
		};
		server.start();
	}

	/** all the values of x-test, as received */
	private String getTestValues(Http2Request request) {
		List<String> values = request.getHeaderValues("x-test");
		return values != null ? String.join(":", values) : "null";
	}

	private void respond(Http2Request request) {
		requestCount.incrementAndGet();
		LinkedBytes body = request.getDataFragmentHead();
		byte[] bytes = new byte[body != null ? (int) body.getBytecount() : 0];
		int i = 0;
		for(LinkedBytes b = body; b != null; b = b.next) {
			System.arraycopy(b.bytes, b.offset, bytes, i, b.length);
			i += b.length;
		}
		lastBody = bytes;
		if("/never".equals(request.getFirstMatchingHeaderValue(":path"))) { return; }
		Http2Response response = request.respond();
		response.appendHeader(Http2HeaderField.STATUS, "200");
		/* reflects a header of the request, as CORS handlers do */
		String origin = request.getFirstMatchingHeaderValue("origin");
		if(origin != null) { response.appendHeader(Http2HeaderField.ACCESS_CONTROL_ALLOW_ORIGIN, origin); }
		if("/large".equals(request.getFirstMatchingHeaderValue(":path"))) { response.appendDataFragment(new LinkedBytes(new byte[LARGE_RESPONSE_SIZE])); }
		response.appendDataFragment(new LinkedBytes(("ok:" + bytes.length + ":"
				+ getTestValues(request)).getBytes(StandardCharsets.UTF_8)));
		response.send();
	}


	/** A normal client must still be served */
	void checkAlive() {
		try(RawHttp2Peer peer = RawHttp2Peer.open(port)) {
			peer.write(frame(HEADERS, END_HEADERS | END_STREAM, 1, get("/alive")));
			byte[] answer = peer.readBody(1, 3000);
			SecurityTest.check(answer != null && new String(answer).startsWith("ok:0"), "server does not answer a normal client any more");
		}
		catch(IOException e) { throw new AssertionError("server does not answer a normal client any more", e); }
	}
}
