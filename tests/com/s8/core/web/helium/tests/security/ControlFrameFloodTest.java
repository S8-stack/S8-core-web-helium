package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.PING;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.concat;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;

import java.util.Arrays;


/**
 * Frames which require an answer, from a client which never reads the answers
 * (CVE-2019-9512).
 * 
 * @see SecurityTest
 */
public final class ControlFrameFloodTest extends SecurityTest {


	public ControlFrameFloodTest() {
		super();
		add("ping-flood", this::pingFlood);
	}


	public static void main(String[] args) {
		new ControlFrameFloodTest().run(args);
	}


	private void pingFlood() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] ping = frame(PING, 0, 0, new byte[8]);
			byte[][] pings = new byte[100][];
			Arrays.fill(pings, ping);
			byte[] chunk = concat(pings);
			long before = usedMemoryMB();
			int n = flood(peer, 3000, chunk); // never reads the answers
			Thread.sleep(300);
			check(n < 3000 || peer.isClosedWithin(1000), "300000 PING accepted, +" + (usedMemoryMB() - before) + " MB of pending answers");
		}
		server.checkAlive();
	}
}
