package com.s8.core.web.helium.tests.security;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;


/**
 * Byte-level HTTP/2 peer: writes whatever frames a test asks for, valid or not.
 * (Helium's own client only produces well-formed traffic.)
 */
class RawHttp2Peer extends RawPeer {

	final static int DATA = 0x0, HEADERS = 0x1, RST_STREAM = 0x3, SETTINGS = 0x4, PING = 0x6, GOAWAY = 0x7,
			WINDOW_UPDATE = 0x8, CONTINUATION = 0x9;

	final static int END_STREAM = 0x1, END_HEADERS = 0x4, PADDED = 0x8;


	static class Frame {
		int type, flags, stream;
		byte[] payload;
	}


	RawHttp2Peer(int port) throws IOException {
		super(port);
	}

	/** @param socket already connected, closed with this peer */
	RawHttp2Peer(Socket socket) throws IOException {
		super(socket);
	}

	static RawHttp2Peer open(int port) throws IOException {
		RawHttp2Peer peer = new RawHttp2Peer(port);
		peer.handshake();
		return peer;
	}

	void handshake() throws IOException {
		write("PRI * HTTP/2.0\r\n\r\nSM\r\n\r\n".getBytes(StandardCharsets.US_ASCII), frame(SETTINGS, 0, 0, new byte[0]));
	}


	static byte[] frame(int type, int flags, int stream, byte[] payload) {
		return frame(type, flags, stream, payload.length, payload);
	}

	/** declaredLength may differ from the payload really given */
	static byte[] frame(int type, int flags, int stream, int declaredLength, byte[] payload) {
		byte[] b = new byte[9 + payload.length];
		b[0] = (byte) (declaredLength >> 16); b[1] = (byte) (declaredLength >> 8); b[2] = (byte) declaredLength;
		b[3] = (byte) type; b[4] = (byte) flags;
		System.arraycopy(int32(stream), 0, b, 5, 4);
		System.arraycopy(payload, 0, b, 9, payload.length);
		return b;
	}

	static byte[] int32(int v) {
		return new byte[] { (byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v };
	}

	/** HPACK literal without indexing, no Huffman; (name, value) pairs */
	static byte[] headers(String... pairs) {
		ByteArrayOutputStream block = new ByteArrayOutputStream();
		for(int i = 0; i < pairs.length; i += 2) {
			block.write(0x00);
			string(block, pairs[i]);
			string(block, pairs[i + 1]);
		}
		return block.toByteArray();
	}

	/** HPACK literal WITH incremental indexing */
	static byte[] indexedHeader(String name, String value) {
		ByteArrayOutputStream block = new ByteArrayOutputStream();
		block.write(0x40);
		string(block, name);
		string(block, value);
		return block.toByteArray();
	}

	private static void string(ByteArrayOutputStream block, String s) {
		byte[] b = s.getBytes(StandardCharsets.ISO_8859_1);
		if(b.length < 127) { block.write(b.length); }
		else {
			block.write(127);
			int v = b.length - 127;
			while(v > 127) { block.write((v & 0x7f) | 0x80); v >>= 7; }
			block.write(v);
		}
		block.writeBytes(b);
	}

	static byte[] get(String path, String... more) {
		return concat(headers(":method", "GET", ":scheme", "http", ":path", path, ":authority", "localhost"), headers(more));
	}

	static byte[] post(String path, String... more) {
		return concat(headers(":method", "POST", ":scheme", "http", ":path", path, ":authority", "localhost"), headers(more));
	}

	static byte[] concat(byte[]... parts) {
		ByteArrayOutputStream all = new ByteArrayOutputStream();
		for(byte[] part : parts) { all.writeBytes(part); }
		return all.toByteArray();
	}


	/** @return null if the connection is closed */
	Frame read(int delay) throws IOException {
		setReadTimeout(delay);
		try {
			int b0 = in.read();
			if(b0 < 0) { return null; }
			int length = (b0 << 16) | (in.readUnsignedByte() << 8) | in.readUnsignedByte();
			Frame f = new Frame();
			f.type = in.readUnsignedByte();
			f.flags = in.readUnsignedByte();
			f.stream = in.readInt() & 0x7fffffff;
			f.payload = new byte[length];
			in.readFully(f.payload);
			return f;
		}
		catch(SocketTimeoutException e) { throw e; }
		catch(IOException e) {
			lastFailure = e; // connection reset
			return null;
		}
	}


	/** @return the body of the response, null if the connection is closed before its end */
	byte[] readBody(int stream, int delay) throws IOException {
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		try {
			while(true) {
				Frame f = read(delay);
				if(f == null) { return null; }
				if(f.stream == stream && f.type == DATA) {
					body.writeBytes(f.payload);
					if((f.flags & END_STREAM) != 0) { return body.toByteArray(); }
				}
			}
		}
		catch(SocketTimeoutException e) { throw new AssertionError("stream " + stream + " never answered", e); }
	}


	/** @return true if the server resets the stream, or closes the connection, within the delay */
	boolean isResetWithin(int stream, int delay) throws IOException {
		try {
			while(true) {
				Frame f = read(delay);
				if(f == null || (f.type == RST_STREAM && f.stream == stream)) { return true; }
			}
		}
		catch(SocketTimeoutException e) {
			lastFailure = e;
			return false;
		}
	}
}
