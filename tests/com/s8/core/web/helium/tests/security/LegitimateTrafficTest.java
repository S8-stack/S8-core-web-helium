package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.CONTINUATION;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.DATA;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.END_STREAM;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.HEADERS;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.WINDOW_UPDATE;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.concat;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.frame;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.get;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.indexedHeader;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.int32;
import static com.s8.core.web.helium.tests.security.RawHttp2Peer.post;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Arrays;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import com.s8.core.web.helium.ssl.SslConfiguration;
import com.s8.core.web.helium.ssl.SslModule;


/**
 * Not attacks: valid traffic, that the protections must not refuse.
 * 
 * @see SecurityTest
 */
public final class LegitimateTrafficTest extends SecurityTest {


	public LegitimateTrafficTest() {
		super();
		add("ok-sequential-requests", this::okSequentialRequests);
		add("ok-large-upload", this::okLargeUpload);
		add("ok-multi-frame-body", this::okMultiFrameBody);
		add("ok-multi-frame-body-tls", this::okMultiFrameBodyTls);
		add("ok-large-response-tls", this::okLargeResponseTls);
		add("ok-max-packet-size", this::okMaxPacketSize);
		add("ok-body-without-content-length", this::okBodyWithoutContentLength);
		add("ok-trailing-empty-data", this::okTrailingEmptyData);
		add("ok-split-header-block", this::okSplitHeaderBlock);
		add("ok-idle-connection-is-kept", this::okIdleConnectionIsKept);
	}


	public static void main(String[] args) {
		new LegitimateTrafficTest().run(args);
	}


	/** more requests than the concurrency limit, and than the slots of the HPACK table */
	private void okSequentialRequests() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			for(int i = 0; i < 1500; i++) {
				int id = 2 * i + 1;
				/* the value is stored in the dynamic table, then read back by index (62 = newest) */
				peer.write(frame(HEADERS, END_HEADERS | END_STREAM, id, concat(get("/"),
						indexedHeader("x-test", "t" + i), indexedHeader("x-other", "v" + i), indexedHeader("x-third", "w" + i),
						new byte[] { (byte) (0x80 | 64) })));
				/* as browsers do while they read the response */
				peer.write(frame(WINDOW_UPDATE, 0, id, int32(1000)));
				byte[] body = peer.readBody(id, 2000);
				check(body != null, "connection closed at request " + i);
				check(new String(body).equals("ok:0:t" + i + ":t" + i), "wrong header at request " + i + ": " + new String(body));
			}
		}
	}


	/** client which respects the flow control windows, as real ones do */
	private void okLargeUpload() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			int total = 1000000, sent = 0, connectionWindow = 65535, streamWindow = 65535;
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "" + total)));
			while(sent < total) {
				int n = Math.min(Math.min(connectionWindow, streamWindow), Math.min(16000, total - sent));
				if(n > 0) {
					peer.write(frame(DATA, sent + n == total ? END_STREAM : 0, 1, new byte[n]));
					sent += n; connectionWindow -= n; streamWindow -= n;
				}
				else {
					RawHttp2Peer.Frame f = peer.read(1000);
					check(f != null, "connection closed after " + sent + " bytes");
					if(f.type == WINDOW_UPDATE) {
						int increment = ByteBuffer.wrap(f.payload).getInt();
						if(f.stream == 0) { connectionWindow += increment; } else { streamWindow += increment; }
					}
				}
			}
			byte[] body = peer.readBody(1, 2000);
			check(body != null && new String(body).startsWith("ok:1000000:"), "wrong answer");
		}
	}


	private void okMultiFrameBody() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) { upload(server, peer); }
	}


	/** with records of 16 KB, the default of most clients */
	private void okMultiFrameBodyTls() throws Exception {
		EchoServer server = new EchoServer("tls");
		try(Socket socket = trustAll().getSocketFactory().createSocket("127.0.0.1", server.port);
				RawHttp2Peer peer = new RawHttp2Peer(socket)) {
			peer.handshake();
			upload(server, peer);
		}
	}


	private void okLargeResponseTls() throws Exception {
		EchoServer server = new EchoServer("tls");
		try(Socket socket = trustAll().getSocketFactory().createSocket("127.0.0.1", server.port);
				RawHttp2Peer peer = new RawHttp2Peer(socket)) {
			peer.handshake();
			for(int id = 1; id < 7; id += 2) {
				peer.write(frame(HEADERS, END_HEADERS | END_STREAM, id, get("/large")));
				peer.write(frame(WINDOW_UPDATE, 0, 0, int32(EchoServer.LARGE_RESPONSE_SIZE + 1000)));
				byte[] body = peer.readBody(id, 3000);
				check(body != null && body.length > EchoServer.LARGE_RESPONSE_SIZE, "incomplete response");
			}
		}
	}


	/** the SSL engine is only limited when the configuration asks for it */
	private void okMaxPacketSize() throws Exception {
		SSLContext context = SSLContext.getDefault();
		int untouched = context.createSSLEngine().getSSLParameters().getMaximumPacketSize();
		SslConfiguration config = new SslConfiguration();
		check(getMaxPacketSize(context, config) == untouched, "engine modified while nothing is set");
		config.SSL_setMaxPacketSize(4096);
		check(getMaxPacketSize(context, config) == 4096, "max-packet-size ignored");
		config.SSL_setMaxPacketSize(SslConfiguration.MAX_PACKET_SIZE_NOT_SET);
		check(getMaxPacketSize(context, config) == untouched, "engine modified while set to -1");
	}


	private static int getMaxPacketSize(SSLContext context, SslConfiguration config) {
		return SslModule.createEngine(context, config, true, false).getSSLParameters().getMaximumPacketSize();
	}


	private static void upload(EchoServer server, RawHttp2Peer peer) throws IOException {
		byte[] content = new byte[60000];
		for(int i = 0; i < content.length; i++) { content[i] = (byte) (i * 31 + (i >> 8)); }
		peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "60000")));
		ByteArrayOutputStream frames = new ByteArrayOutputStream();
		for(int i = 0; i < 60000; i += 15000) {
			frames.writeBytes(frame(DATA, i == 45000 ? END_STREAM : 0, 1, Arrays.copyOfRange(content, i, i + 15000)));
		}
		peer.write(frames.toByteArray());
		byte[] body = peer.readBody(1, 3000);
		check(body != null, "upload of 60000 bytes refused");
		check(Arrays.equals(server.lastBody, content), "body altered: " + server.lastBody.length + " bytes delivered instead of 60000");
	}


	/** test client only: the certificates of config/s2 are self-signed and expired */
	private static SSLContext trustAll() throws Exception {
		SSLContext context = SSLContext.getInstance("TLSv1.3");
		context.init(null, new TrustManager[] { new X509TrustManager() {
			@Override public void checkClientTrusted(X509Certificate[] chain, String type) { }
			@Override public void checkServerTrusted(X509Certificate[] chain, String type) { }
			@Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
		} }, new SecureRandom());
		return context;
	}


	private void okBodyWithoutContentLength() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-type", "text/plain")));
			peer.write(frame(DATA, 0, 1, new byte[100]), frame(DATA, END_STREAM, 1, new byte[20]));
			byte[] body = peer.readBody(1, 1000);
			check(body != null && new String(body).startsWith("ok:120"), "wrong body");
		}
	}


	private void okTrailingEmptyData() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			for(int id = 1; id < 10; id += 2) {
				peer.write(frame(HEADERS, END_HEADERS, id, post("/", "content-length", "10")));
				peer.write(frame(DATA, 0, id, new byte[10]));
				Thread.sleep(50); // response sent before the end of the stream
				peer.write(frame(DATA, END_STREAM, id, new byte[0]));
				byte[] body = peer.readBody(id, 1000);
				check(body != null && new String(body).startsWith("ok:10"), "connection closed");
			}
			check(server.requestCount.get() == 5, "expected 5 requests, got " + server.requestCount.get());
		}
	}


	private void okSplitHeaderBlock() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = get("/", "x-test", "split-in-the-middle");
			int cut = block.length - 8; // within the value
			peer.write(frame(HEADERS, END_STREAM, 1, Arrays.copyOf(block, cut)),
					frame(CONTINUATION, END_HEADERS, 1, Arrays.copyOfRange(block, cut, block.length)));
			byte[] body = peer.readBody(1, 1000);
			check(body != null && new String(body).equals("ok:0:split-in-the-middle"), "header block over two frames not understood");
		}
	}


	/** sessions of the upper layers live on the connection: idle does not mean abusive */
	private void okIdleConnectionIsKept() throws Exception {
		EchoServer server = new EchoServer();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			for(int id = 1; id <= 3; id += 2) {
				peer.write(frame(HEADERS, END_HEADERS | END_STREAM, id, get("/")));
				check(peer.readBody(id, 1000) != null, "idle connection closed");
				Thread.sleep(3000);
			}
		}
	}
}
