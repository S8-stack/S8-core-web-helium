package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.WINDOW_UPDATE;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.concat;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.get;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.int32;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.post;



/**
 * Streams opened without limit, or used in a way that multiplies the requests.
 * 
 * @see SecurityTest
 */
public final class StreamExhaustionTest extends SecurityTest {


	public StreamExhaustionTest() {
		super();
		add("stream-flood", this::streamFlood);
		add("window-update-idle-streams", this::windowUpdateOnIdleStreams);
		add("many-requests-on-one-stream", this::manyRequestsOnOneStream);
	}


	public static void main(String[] args) {
		new StreamExhaustionTest().run(args);
	}


	private void streamFlood() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = post("/", "content-length", "10");
			int n = flood(peer, 5000, i -> frame(HEADERS, END_HEADERS, 2 * i + 1, block));
			check(n < 5000 || peer.isClosedWithin(1000), "5000 concurrent unfinished streams accepted (128 announced)");
		}
		server.checkAlive();
	}


	private void windowUpdateOnIdleStreams() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			long before = usedMemoryMB();
			int n = flood(peer, 2000, i -> {
				byte[][] frames = new byte[100][];
				for(int k = 0; k < 100; k++) { frames[k] = frame(WINDOW_UPDATE, 0, 2 * (100 * i + k) + 1, int32(1)); }
				return concat(frames);
			});
			Thread.sleep(500);
			check(n < 2000 || peer.isClosedWithin(1000), "200000 never-opened streams kept in memory, +" + (usedMemoryMB() - before) + " MB");
		}
		server.checkAlive();
	}


	private void manyRequestsOnOneStream() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] request = frame(HEADERS, END_HEADERS, 1, get("/"));
			flood(peer, 500, request);
			Thread.sleep(300);
			check(server.requestCount.get() <= 1, server.requestCount.get() + " requests executed on a single stream");
		}
		server.checkAlive();
	}
}
