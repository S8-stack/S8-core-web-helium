package com.s8.core.web.helium.tests.security;

import java.io.IOException;


/**
 * Many connections to the same server, closed together.
 */
class PeerGroup implements AutoCloseable {

	private final RawPeer[] peers;


	PeerGroup(int port, int count) throws IOException {
		super();
		peers = new RawPeer[count];
		try {
			for(int i = 0; i < count; i++) { peers[i] = RawPeer.connect(port); }
		}
		catch(IOException e) {
			close();
			throw e;
		}
	}


	void write(int index, byte[] bytes) throws IOException {
		peers[index].write(bytes);
	}


	boolean isClosedWithin(int index, int delay) {
		return peers[index].isClosedWithin(delay);
	}


	@Override
	public void close() throws IOException {
		for(RawPeer peer : peers) { if(peer != null) { peer.close(); } }
	}
}
