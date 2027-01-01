package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.concat;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.get;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.indexedHeader;

import java.util.Arrays;


/**
 * A few bytes of HPACK, the compression of HTTP/2 headers, make the server allocate or
 * decode megabytes.
 * 
 * @see SecurityTest
 */
public final class HpackBombTest extends SecurityTest {


	public HpackBombTest() {
		super();
		add("hpack-table-size-bomb", this::hpackTableSizeBomb);
		add("hpack-indexed-bomb", this::hpackIndexedBomb);
	}


	public static void main(String[] args) {
		new HpackBombTest().run(args);
	}


	private void hpackTableSizeBomb() throws Exception {
		EchoServer server = new EchoServer();
		long before = usedMemoryMB();
		/* dynamic table size update to 2^28 + 30: 5 bytes of HPACK */
		byte[] bomb = { 0x3f, (byte) 0xff, (byte) 0xff, (byte) 0xff, 0x7f };
		byte[] request = frame(HEADERS, END_HEADERS | END_STREAM, 1, concat(bomb, get("/")));
		try(RawHttp2Peer peer1 = RawHttp2Peer.open(server.port); RawHttp2Peer peer2 = RawHttp2Peer.open(server.port)) {
			peer1.write(request);
			peer2.write(request);
			Thread.sleep(700);
			long delta = usedMemoryMB() - before;
			check(delta < 50, "two 5-byte size updates made the server hold " + delta + " MB");
			check(peer1.isClosedWithin(1000) && peer2.isClosedWithin(1000), "oversized table accepted");
		}
		server.checkAlive();
	}


	private void hpackIndexedBomb() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			/* one 1000-byte header stored in the dynamic table, then referenced 10000 times: 10 MB decoded from 11 kB */
			byte[] references = new byte[10000];
			Arrays.fill(references, (byte) (0x80 | 62));
			peer.write(frame(HEADERS, END_HEADERS | END_STREAM, 1,
					concat(get("/"), indexedHeader("x-big", "b".repeat(1000)), references)));
			check(peer.isClosedWithin(1500), "10 MB header list accepted from an 11 kB block");
		}
		check(server.requestCount.get() == 0, "request with a 10 MB header list was delivered");
		server.checkAlive();
	}
}
