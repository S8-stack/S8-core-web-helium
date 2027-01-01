package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.post;



/**
 * Connections held for free: too many of them, or requests that never complete
 * (slowloris).
 * 
 * @see SecurityTest
 */
public final class ConnectionExhaustionTest extends SecurityTest {


	public ConnectionExhaustionTest() {
		super();
		add("slowloris", this::slowloris);
		add("connection-flood", this::connectionFlood);
	}


	public static void main(String[] args) {
		new ConnectionExhaustionTest().run(args);
	}


	private void slowloris() throws Exception {
		EchoServer server = new EchoServer();
		try(RawPeer silent = RawPeer.connect(server.port); RawHttp2Peer partial = RawHttp2Peer.open(server.port);
				RawHttp2Peer body = RawHttp2Peer.open(server.port)) {
			partial.write(new byte[] { 0, 0, 50, 1 }); // beginning of a frame
			body.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "10")));
			check(partial.isClosedWithin(4000), "connection with an unfinished frame never closed");
			check(body.isClosedWithin(4000), "connection with an unfinished body never closed");
			check(silent.isClosedWithin(4000), "silent connection never closed");
		}
		server.checkAlive();
	}


	private void connectionFlood() throws Exception {
		EchoServer server = new EchoServer();
		try(PeerGroup peers = new PeerGroup(server.port, 80)) {
			int nRefused = 0;
			for(int i = 60; i < 80; i++) { if(peers.isClosedWithin(i, 300)) { nRefused++; } }
			check(nRefused == 20, "connections above the limit of 50 accepted");
		}
		Thread.sleep(300);
		server.checkAlive(); // slots are released
	}
}
