package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.DATA;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.SETTINGS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.post;



/**
 * Request bodies kept in memory without limit.
 * 
 * @see SecurityTest
 */
public final class BodyMemoryTest extends SecurityTest {


	public BodyMemoryTest() {
		super();
		add("endless-body", this::endlessBody);
		add("unanswered-bodies", this::unansweredBodies);
		add("peer-raises-our-frame-size", this::peerRaisesOurFrameSize);
	}


	public static void main(String[] args) {
		new BodyMemoryTest().run(args);
	}


	private void endlessBody() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-type", "text/plain")));
			byte[] data = frame(DATA, 0, 1, new byte[16000]);
			long before = usedMemoryMB();
			int n = flood(peer, 3000, data);
			Thread.sleep(300);
			long delta = usedMemoryMB() - before;
			check(delta < 10, "48 MB body kept in memory (+" + delta + " MB), limit is 4 MB");
			check(n < 3000 || peer.isResetWithin(1, 1000), "48 MB body accepted, limit is 4 MB");
		}
		check(server.requestCount.get() == 0, "request above the limit delivered");
		server.checkAlive();
	}


	/** bodies already delivered, to an application which has not answered yet */
	private void unansweredBodies() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			for(int id = 1; id < 40; id += 2) {
				peer.write(frame(HEADERS, END_HEADERS, id, post("/never", "content-type", "text/plain")));
				for(int i = 0; i < 64; i++) { peer.write(frame(DATA, i == 63 ? END_STREAM : 0, id, new byte[16000])); }
			}
			Thread.sleep(500);
			int n = server.requestCount.get();
			check(n >= 1 && n <= 4, n + " requests of 1 MB kept, limit is 4 MB");
		}
		server.checkAlive();
	}


	private void peerRaisesOurFrameSize() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			/* the peer's MAX_FRAME_SIZE limits what WE send, not what we accept */
			peer.write(frame(SETTINGS, 0, 0, new byte[] { 0, 5, 0, (byte) 0xff, (byte) 0xff, (byte) 0xff }));
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "1000000")));
			peer.write(frame(DATA, END_STREAM, 1, 1000000, new byte[1000]));
			check(peer.isClosedWithin(1000), "1 MB frame accepted although 16 kB is the limit");
		}
		server.checkAlive();
	}
}
