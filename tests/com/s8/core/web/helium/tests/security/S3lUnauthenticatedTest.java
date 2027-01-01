package com.s8.core.web.helium.tests.security;



/**
 * What a peer can obtain from an S3L server without knowing the key.
 * 
 * @see SecurityTest
 */
public final class S3lUnauthenticatedTest extends SecurityTest {


	public S3lUnauthenticatedTest() {
		super();
		add("s3l-unauthenticated-allocation", this::s3lAllocation);
	}


	public static void main(String[] args) {
		new S3lUnauthenticatedTest().run(args);
	}


	private void s3lAllocation() throws Exception {
		EchoServer server = new EchoServer("s3l");
		long before = usedMemoryMB();
		try(PeerGroup peers = new PeerGroup(server.port, 8)) {
			Thread.sleep(500);
			long delta = usedMemoryMB() - before;
			check(delta < 50, "8 connections without the key hold " + delta + " MB");

			/* DATA chunk frame declaring 512 MB, without knowing the key */
			byte[] header = new byte[2 + 18];
			header[0] = 0x27;
			header[4] = 0x20;
			peers.write(0, header);
			check(peers.isClosedWithin(0, 1000), "512 MB chunk announced without the key: connection kept");
		}
		/* the loop must still accept, and react */
		try(RawPeer last = RawPeer.connect(server.port)) {
			last.write(new byte[] { 0x01, 0x00 });
			check(last.isClosedWithin(1000), "S3L server does not react any more");
		}
	}
}
