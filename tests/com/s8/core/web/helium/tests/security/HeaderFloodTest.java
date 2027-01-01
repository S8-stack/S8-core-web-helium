package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.CONTINUATION;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;

import java.util.Arrays;


/**
 * Headers that never end, kept in memory by the server (CVE-2024-27316 for the
 * CONTINUATION frames).
 * 
 * @see SecurityTest
 */
public final class HeaderFloodTest extends SecurityTest {


	public HeaderFloodTest() {
		super();
		add("headers-flood", () -> headerFlood(HEADERS));
		add("continuation-flood", () -> headerFlood(CONTINUATION));
		add("http1-endless-head", this::http1EndlessHead);
	}


	public static void main(String[] args) {
		new HeaderFloodTest().run(args);
	}


	private void headerFlood(int type) throws Exception {
		EchoServer server = new EchoServer();
		long before = usedMemoryMB();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = new byte[16380];
			/* smallest literal: name "a", value "b" */
			for(int i = 0; i + 5 <= block.length; i += 5) { block[i] = 0; block[i+1] = 1; block[i+2] = 'a'; block[i+3] = 1; block[i+4] = 'b'; }
			byte[] first = frame(HEADERS, 0, 1, block), next = frame(type, 0, 1, block);
			int n = flood(peer, 800, i -> i == 0 ? first : next);
			Thread.sleep(300);
			long delta = usedMemoryMB() - before;
			check(n < 800 || peer.isClosedWithin(1000), "800 header frames (12 MB) accepted for one request, memory +" + delta + " MB");
		}
		server.checkAlive();
	}


	private void http1EndlessHead() throws Exception {
		int port = Http1EchoServer.start();
		try(RawPeer peer = RawPeer.connect(port)) {
			byte[] chunk = new byte[1 << 14];
			Arrays.fill(chunk, (byte) 'a');
			peer.write("GET /".getBytes());
			int n = flood(peer, 64, chunk);
			check(n < 64 || peer.isClosedWithin(1000), "1 MB request line accepted");
		}
		Http1EchoServer.checkAlive(port, "GET / HTTP/1.1\r\n\r\n");
	}
}
