package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.RST_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.concat;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.get;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.int32;



/**
 * Requests cancelled as soon as they are sent: they cost nothing to the client, never reach
 * the limit of concurrent streams, but are executed (CVE-2023-44487).
 * 
 * @see SecurityTest
 */
public final class RapidResetTest extends SecurityTest {


	public RapidResetTest() {
		super();
		add("rapid-reset", this::rapidReset);
	}


	public static void main(String[] args) {
		new RapidResetTest().run(args);
	}


	private void rapidReset() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = get("/");
			int n = flood(peer, 5000, i -> concat(
					frame(HEADERS, END_HEADERS | END_STREAM, 2 * i + 1, block),
					frame(RST_STREAM, 0, 2 * i + 1, int32(8))));
			boolean isClosed = n < 5000 || peer.isClosedWithin(1000);
			check(isClosed, "5000 open+reset accepted, " + server.requestCount.get() + " requests executed");
		}
		check(server.requestCount.get() < 1000, server.requestCount.get() + " cancelled requests executed");
		server.checkAlive();
	}
}
