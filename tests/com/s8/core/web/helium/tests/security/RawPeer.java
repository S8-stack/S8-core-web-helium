package com.s8.core.web.helium.tests.security;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;


/**
 * Byte-level client: writes anything, valid or not. Owns its socket.
 */
class RawPeer implements AutoCloseable {

	private final Socket socket;

	private final OutputStream out;

	protected final DataInputStream in;

	/** what ended the last wait, for debugging */
	IOException lastFailure;


	RawPeer(int port) throws IOException {
		super();
		this.socket = new Socket("127.0.0.1", port);
		this.out = socket.getOutputStream();
		this.in = new DataInputStream(socket.getInputStream());
	}


	/** @param socket already connected, closed with this peer */
	RawPeer(Socket socket) throws IOException {
		super();
		this.socket = socket;
		this.out = socket.getOutputStream();
		this.in = new DataInputStream(socket.getInputStream());
	}


	static RawPeer connect(int port) throws IOException {
		return new RawPeer(port);
	}


	void write(byte[]... parts) throws IOException {
		for(byte[] part : parts) { out.write(part); }
		out.flush();
	}


	/** @param delay in milliseconds, before a SocketTimeoutException */
	void setReadTimeout(int delay) throws IOException {
		socket.setSoTimeout(delay);
	}


	/** @return true if the server closes the connection within the delay (what it sends before is ignored) */
	boolean isClosedWithin(int delay) {
		byte[] ignored = new byte[8192];
		long end = System.currentTimeMillis() + delay;
		try {
			while(true) {
				int left = (int) (end - System.currentTimeMillis());
				if(left <= 0) { return false; }
				setReadTimeout(left);
				if(in.read(ignored) < 0) { return true; }
			}
		}
		catch(IOException e) {
			lastFailure = e;
			/* otherwise: connection reset */
			return !(e instanceof java.net.SocketTimeoutException);
		}
	}


	@Override
	public void close() throws IOException {
		socket.close();
	}
}
