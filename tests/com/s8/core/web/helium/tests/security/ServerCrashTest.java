package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.get;

import java.util.concurrent.atomic.AtomicInteger;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.std.StdRxServer;


/**
 * One request (or connection) stops the server for everybody: an unexpected exception
 * ends the selector loop, or an operation never completes.
 * 
 * @see SecurityTest
 */
public final class ServerCrashTest extends SecurityTest {


	public ServerCrashTest() {
		super();
		add("loop-survives-handler-exception", this::loopSurvivesHandlerException);
		add("http1-bad-content-length", this::http1BadContentLength);
		add("empty-response-header", this::emptyResponseHeader);
	}


	public static void main(String[] args) {
		new ServerCrashTest().run(args);
	}


	private void loopSurvivesHandlerException() throws Exception {
		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();
		HeWebConfiguration config = new HeWebConfiguration();
		config.port = findFreePort();
		AtomicInteger count = new AtomicInteger();
		StdRxServer server = new StdRxServer(ng, config);
		server.bindHandler(connection -> {
			count.incrementAndGet();
			throw new IllegalStateException("unexpected failure of an upper layer, for " + connection);
		});
		server.start();
		for(int i = 0; i < 3; i++) {
			try(RawPeer peer = RawPeer.connect(config.port)) {
				check(peer.isClosedWithin(1500), "connection #" + i + " left open after a failure");
			}
		}
		check(count.get() == 3, "selector loop died after " + count.get() + " connection(s)");
	}


	private void http1BadContentLength() throws Exception {
		int port = Http1EchoServer.start();
		try(RawPeer peer = RawPeer.connect(port)) {
			peer.write("GET / HTTP/1.1\r\nContent-Length: abc\r\n\r\n".getBytes());
			Thread.sleep(300);
		}
		Http1EchoServer.checkAlive(port, "GET / HTTP/1.1\r\n\r\n");
		Http1EchoServer.checkAlive(port, "GET /a/b HT", "TP/1.1\r\n\r\n");
	}


	private void emptyResponseHeader() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			peer.write(frame(HEADERS, END_HEADERS | END_STREAM, 1, get("/", "origin", "")));
			Thread.sleep(300);
			server.checkAlive();
			check(peer.readBody(1, 1500) != null, "request with an empty header value not answered");
		}
	}
}
