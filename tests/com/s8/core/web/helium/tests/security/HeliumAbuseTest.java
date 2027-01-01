package com.s8.core.web.helium.tests.security;

import static com.s8.core.web.helium.tests.security.RawHttp2Peer.*;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http1.HTTP1_Server;
import com.s8.core.web.helium.http1.Http1Connection;
import com.s8.core.web.helium.http1.Http1ConnectionController;
import com.s8.core.web.helium.http1.headers.ContentLength;
import com.s8.core.web.helium.http1.messages.HTTP1_Request;
import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.http2.HTTP2_Server;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;
import com.s8.core.web.helium.rx.std.StdRxServer;
import com.s8.core.web.helium.s3l.std.StdS3lServer;
import com.s8.core.web.helium.ssl.SslServer;


/**
 * <h1>HeliumAbuseTest</h1>
 * <p>
 * Plays hostile peers against local helium servers (loopback only) and checks
 * that each attack is cut short AND that the server still answers a normal
 * client afterwards. A few legitimate exchanges check that the protections do
 * not refuse valid traffic.
 * </p>
 * <p>
 * Run from the root of the project (keystores are in {@code config}), with
 * {@code -Xmx1g}. Arguments: names of the scenarios to play (default: all).
 * Exit code 0 on PASS, 1 on FAIL.
 * </p>
 */
public class HeliumAbuseTest {


	private interface Scenario { void play() throws Exception; }

	private static final List<String> failures = new ArrayList<>();

	private static int nextPort = Integer.getInteger("helium.test.port", 15200);


	public static void main(String[] args) throws Exception {
		List<String> selection = Arrays.asList(args);

		/* <attacks> */
		play(selection, "loop-survives-handler-exception", HeliumAbuseTest::loopSurvivesHandlerException);
		play(selection, "http1-bad-content-length", HeliumAbuseTest::http1BadContentLength);
		play(selection, "http1-endless-head", HeliumAbuseTest::http1EndlessHead);
		play(selection, "hpack-table-size-bomb", HeliumAbuseTest::hpackTableSizeBomb);
		play(selection, "headers-flood", () -> headerFlood(HEADERS));
		play(selection, "continuation-flood", () -> headerFlood(CONTINUATION));
		play(selection, "hpack-indexed-bomb", HeliumAbuseTest::hpackIndexedBomb);
		play(selection, "empty-response-header", HeliumAbuseTest::emptyResponseHeader);
		play(selection, "stream-flood", HeliumAbuseTest::streamFlood);
		play(selection, "window-update-idle-streams", HeliumAbuseTest::windowUpdateOnIdleStreams);
		play(selection, "rapid-reset", HeliumAbuseTest::rapidReset);
		play(selection, "ping-flood", HeliumAbuseTest::pingFlood);
		play(selection, "peer-raises-our-frame-size", HeliumAbuseTest::peerRaisesOurFrameSize);
		play(selection, "endless-body", HeliumAbuseTest::endlessBody);
		play(selection, "many-requests-on-one-stream", HeliumAbuseTest::manyRequestsOnOneStream);
		play(selection, "slowloris", HeliumAbuseTest::slowloris);
		play(selection, "connection-flood", HeliumAbuseTest::connectionFlood);
		play(selection, "s3l-unauthenticated-allocation", HeliumAbuseTest::s3lAllocation);
		/* </attacks> */

		/* <legitimate traffic> */
		play(selection, "unanswered-bodies", HeliumAbuseTest::unansweredBodies);

		play(selection, "ok-large-upload", HeliumAbuseTest::okLargeUpload);
		play(selection, "ok-sequential-requests", HeliumAbuseTest::okSequentialRequests);
		play(selection, "ok-multi-frame-body", () -> okMultiFrameBody(false));
		play(selection, "ok-multi-frame-body-tls", () -> okMultiFrameBody(true));
		play(selection, "ok-body-without-content-length", HeliumAbuseTest::okBodyWithoutContentLength);
		play(selection, "ok-trailing-empty-data", HeliumAbuseTest::okTrailingEmptyData);
		play(selection, "ok-split-header-block", HeliumAbuseTest::okSplitHeaderBlock);
		play(selection, "ok-idle-connection-is-kept", HeliumAbuseTest::okIdleConnectionIsKept);
		/* </legitimate traffic> */

		System.out.println(failures.isEmpty() ? "[HeliumAbuseTest] PASS" : "[HeliumAbuseTest] FAIL " + failures);
		System.exit(failures.isEmpty() ? 0 : 1);
	}


	private static void play(List<String> selection, String name, Scenario scenario) {
		if(!selection.isEmpty() && !selection.contains(name)) { return; }
		String outcome = "pass";
		try { scenario.play(); }
		catch(Throwable e) {
			failures.add(name);
			outcome = "FAIL: " + (e instanceof AssertionError ? e.getMessage() : e.toString());
		}
		System.out.println("[HeliumAbuseTest] " + name + " -> " + outcome);
	}

	private static void check(boolean condition, String message) {
		if(!condition) { throw new AssertionError(message); }
	}


	/* <fixtures> */

	/** short delays and small limits, so that tests are quick */
	private static void setLimits(HeWebConfiguration config) {
		config.http2Layer.requestTimeout = 1500; //@limits
		config.http2Layer.maxRequestBodySize = 4 * 1024 * 1024; //@limits
		config.rxLayer.maxConnections = 50; //@limits
	}

	private static class EchoServer {

		final int port = nextPort++;
		final AtomicInteger requestCount = new AtomicInteger();
		final HTTP2_Server server;

		/** body size of the last request */
		volatile byte[] lastBody;

		EchoServer(String transport) throws Exception {
			SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
			ng.start();
			HeWebConfiguration config = transport.equals("tls") ?
					HeWebConfiguration.loadConfig("config/http2/server_config.xml") : new HeWebConfiguration();
			config.http2Layer.isHTTP2Verbose = false;
			config.port = port;
			setLimits(config);
			HeEndpoint endpoint = new StdRxServer(ng, config);
			if(transport.equals("tls")) { endpoint = new SslServer(endpoint, config); }
			if(transport.equals("s3l")) {
				config.s3lLayer.setInitialKey("0123456789abcdef0123456789abcdef");
				endpoint = new StdS3lServer(endpoint, config);
			}
			server = new HTTP2_Server(endpoint, config) {
				@Override
				public StdHttp2ConnectionController createHttp2Controller() {
					return new StdHttp2ConnectionController() {
						@Override public void onBound() { }
						@Override public void initialize() { }
						@Override public void onClosed(HeEvent event) { }
						@Override public void onMessageReceived(Http2Request request) { respond(request); }
					};
				}
			};
			server.start();
		}

		/** all the values of x-test, as received */
		private String getTestValues(Http2Request request) {
			List<String> values = request.getHeaderValues("x-test");
			return values != null ? String.join(":", values) : "null";
		}

		private void respond(Http2Request request) {
			requestCount.incrementAndGet();
			LinkedBytes body = request.getDataFragmentHead();
			byte[] bytes = new byte[body != null ? (int) body.getBytecount() : 0];
			int i = 0;
			for(LinkedBytes b = body; b != null; b = b.next) {
				System.arraycopy(b.bytes, b.offset, bytes, i, b.length);
				i += b.length;
			}
			lastBody = bytes;
			if("/never".equals(request.getFirstMatchingHeaderValue(":path"))) { return; }
			Http2Response response = request.respond();
			response.appendHeader(Http2HeaderField.STATUS, "200");
			/* reflects a header of the request, as CORS handlers do */
			String origin = request.getFirstMatchingHeaderValue("origin");
			if(origin != null) { response.appendHeader(Http2HeaderField.ACCESS_CONTROL_ALLOW_ORIGIN, origin); }
			response.appendDataFragment(new LinkedBytes(("ok:" + bytes.length + ":"
					+ getTestValues(request)).getBytes(StandardCharsets.UTF_8)));
			response.send();
		}

		/** A normal client must still be served */
		void checkAlive() throws IOException {
			try(RawHttp2Peer peer = RawHttp2Peer.open(port)) {
				peer.write(frame(HEADERS, END_HEADERS | END_STREAM, 1, get("/alive")));
				byte[] body = peer.readBody(1, 3000);
				check(body != null && new String(body).startsWith("ok:0"), "server does not answer a normal client any more");
			}
			catch(IOException e) { throw new AssertionError("server does not answer a normal client any more (" + e.getMessage() + ")"); }
		}
	}

	private static long usedMemoryMB() {
		for(int i = 0; i < 3; i++) { System.gc(); }
		long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
		for(BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) { used += pool.getMemoryUsed(); }
		return used >> 20;
	}

	/** Write the same bytes until the server closes, or maxCount times */
	private static int flood(RawHttp2Peer peer, int maxCount, java.util.function.IntFunction<byte[]> chunk) {
		for(int i = 0; i < maxCount; i++) {
			try { peer.write(chunk.apply(i)); } catch(IOException e) { return i; }
		}
		return maxCount;
	}

	/* </fixtures> */


	/* <attacks> */

	private static void loopSurvivesHandlerException() throws Exception {
		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();
		HeWebConfiguration config = new HeWebConfiguration();
		config.port = nextPort++;
		AtomicInteger count = new AtomicInteger();
		StdRxServer server = new StdRxServer(ng, config);
		server.bindHandler(connection -> {
			count.incrementAndGet();
			throw new IllegalStateException("unexpected failure of an upper layer");
		});
		server.start();
		for(int i = 0; i < 3; i++) {
			try(Socket socket = new Socket("127.0.0.1", config.port)) {
				socket.setSoTimeout(1500);
				boolean isClosed;
				try { isClosed = socket.getInputStream().read() < 0; }
				catch(java.net.SocketTimeoutException e) { isClosed = false; }
				catch(IOException e) { isClosed = true; }
				check(isClosed, "connection #" + i + " left open after a failure");
			}
		}
		check(count.get() == 3, "selector loop died after " + count.get() + " connection(s)");
	}

	private static int startHttp1(AtomicInteger count) throws Exception {
		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();
		HeWebConfiguration config = new HeWebConfiguration();
		config.port = nextPort++;
		HTTP1_Server server = new HTTP1_Server(new StdRxServer(ng, config), config) {
			@Override
			public Http1Connection createRxController(HeConnection rxConnection) {
				Http1Connection http1 = super.createRxController(rxConnection);
				http1.bind(new Http1ConnectionController() {
					@Override public void initialize() { }
					@Override public void onReceivedRequest(HTTP1_Request request) {
						count.incrementAndGet();
						HTTP1_Response response = new HTTP1_Response();
						response.line.statusCode = 200;
						response.line.statusText = "OK";
						response.contentLength = new ContentLength(0);
						connection.push(response);
					}
				});
				return http1;
			}
		};
		server.start();
		return config.port;
	}

	private static void http1Get(int port, String... parts) throws IOException, InterruptedException {
		try(Socket socket = new Socket("127.0.0.1", port)) {
			socket.setSoTimeout(2000);
			for(String part : parts) {
				socket.getOutputStream().write(part.getBytes());
				socket.getOutputStream().flush();
				Thread.sleep(50);
			}
			check(socket.getInputStream().read() == 'H', "no HTTP/1 response");
		}
		catch(java.net.SocketTimeoutException e) { throw new AssertionError("HTTP/1 server does not answer any more"); }
	}

	private static void http1BadContentLength() throws Exception {
		AtomicInteger count = new AtomicInteger();
		int port = startHttp1(count);
		try(Socket socket = new Socket("127.0.0.1", port)) {
			socket.getOutputStream().write("GET / HTTP/1.1\r\nContent-Length: abc\r\n\r\n".getBytes());
			Thread.sleep(300);
		}
		http1Get(port, "GET / HTTP/1.1\r\n\r\n");
		/* request cut in two segments */
		http1Get(port, "GET /a/b HT", "TP/1.1\r\n\r\n");
	}

	private static void http1EndlessHead() throws Exception {
		AtomicInteger count = new AtomicInteger();
		int port = startHttp1(count);
		try(Socket socket = new Socket("127.0.0.1", port)) {
			OutputStream out = socket.getOutputStream();
			byte[] chunk = new byte[1 << 14];
			Arrays.fill(chunk, (byte) 'a');
			out.write("GET /".getBytes());
			boolean isRefused = false;
			socket.setSoTimeout(1000);
			try {
				for(int i = 0; i < 64; i++) { out.write(chunk); }
				isRefused = socket.getInputStream().read() < 0;
			}
			catch(java.net.SocketTimeoutException e) { /* still open */ }
			catch(IOException e) { isRefused = true; }
			check(isRefused, "1 MB request line accepted");
		}
		http1Get(port, "GET / HTTP/1.1\r\n\r\n");
	}

	private static void hpackTableSizeBomb() throws Exception {
		EchoServer server = new EchoServer("plain");
		long before = usedMemoryMB();
		List<RawHttp2Peer> peers = new ArrayList<>();
		/* dynamic table size update to 2^28 + 30: 6 bytes of HPACK */
		byte[] bomb = { 0x3f, (byte) 0xff, (byte) 0xff, (byte) 0xff, 0x7f };
		for(int i = 0; i < 2; i++) {
			RawHttp2Peer peer = RawHttp2Peer.open(server.port);
			peers.add(peer);
			peer.write(frame(HEADERS, END_HEADERS | END_STREAM, 1, concat(bomb, get("/"))));
		}
		Thread.sleep(700);
		long delta = usedMemoryMB() - before;
		boolean isClosed = peers.get(0).isClosedWithin(1000);
		for(RawHttp2Peer peer : peers) { peer.close(); }
		check(delta < 50, "two 6-byte header blocks made the server hold " + delta + " MB");
		check(isClosed, "oversized table accepted");
		server.checkAlive();
	}

	private static void headerFlood(int type) throws Exception {
		EchoServer server = new EchoServer("plain");
		long before = usedMemoryMB();
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = new byte[16380];
			/* smallest literal: name "a", value "b" */
			for(int i = 0; i + 5 <= block.length; i += 5) { block[i] = 0; block[i+1] = 1; block[i+2] = 'a'; block[i+3] = 1; block[i+4] = 'b'; }
			byte[] first = frame(HEADERS, 0, 1, block), next = frame(type, 0, 1, block);
			int n = flood(peer, 800, i -> i == 0 ? first : next);
			Thread.sleep(300);
			long delta = usedMemoryMB() - before;
			check(n < 800 || peer.isClosedWithin(1000), "800 header frames (12 MB) accepted for one request, memory +" + delta + " MB");
		}
		server.checkAlive();
	}

	private static void hpackIndexedBomb() throws Exception {
		EchoServer server = new EchoServer("plain");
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

	private static void emptyResponseHeader() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			peer.write(frame(HEADERS, END_HEADERS | END_STREAM, 1, get("/", "origin", "")));
			Thread.sleep(300);
			server.checkAlive();
			check(peer.readBody(1, 1500) != null, "request with an empty header value not answered");
		}
	}

	private static void streamFlood() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = post("/", "content-length", "10");
			int n = flood(peer, 5000, i -> frame(HEADERS, END_HEADERS, 2 * i + 1, block));
			check(n < 5000 || peer.isClosedWithin(1000), "5000 concurrent unfinished streams accepted (128 announced)");
		}
		server.checkAlive();
	}

	private static void windowUpdateOnIdleStreams() throws Exception {
		EchoServer server = new EchoServer("plain");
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

	private static void rapidReset() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = get("/");
			int n = flood(peer, 5000, i -> concat(
					frame(HEADERS, END_HEADERS | END_STREAM, 2 * i + 1, block),
					frame(RST_STREAM, 0, 2 * i + 1, int32(8))));
			boolean isClosed = n < 5000 || peer.isClosedWithin(1000);
			check(isClosed, "5000 open+reset accepted, " + server.requestCount.get() + " requests executed");
		}
		check(server.requestCount.get() < 1000, server.requestCount.get() + " cancelled requests executed");
		server.checkAlive();
	}

	private static void pingFlood() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] ping = frame(PING, 0, 0, new byte[8]);
			byte[][] pings = new byte[100][];
			Arrays.fill(pings, ping);
			byte[] chunk = concat(pings);
			long before = usedMemoryMB();
			int n = flood(peer, 3000, i -> chunk); // never reads the answers
			Thread.sleep(300);
			check(n < 3000 || peer.isClosedWithin(1000), "300000 PING accepted, +" + (usedMemoryMB() - before) + " MB of pending answers");
		}
		server.checkAlive();
	}

	private static void peerRaisesOurFrameSize() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			/* the peer's MAX_FRAME_SIZE limits what WE send, not what we accept */
			peer.write(frame(SETTINGS, 0, 0, new byte[] { 0, 5, 0, (byte) 0xff, (byte) 0xff, (byte) 0xff }));
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "1000000")));
			peer.write(frame(DATA, END_STREAM, 1, 1000000, new byte[1000]));
			check(peer.isClosedWithin(1000), "1 MB frame accepted although 16 kB is the limit");
		}
		server.checkAlive();
	}

	private static void endlessBody() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-type", "text/plain")));
			byte[] data = frame(DATA, 0, 1, new byte[16000]);
			long before = usedMemoryMB();
			int n = flood(peer, 3000, i -> data);
			Thread.sleep(300);
			long delta = usedMemoryMB() - before;
			check(delta < 10, "48 MB body kept in memory (+" + delta + " MB), limit is 4 MB");
			check(n < 3000 || peer.isResetWithin(1, 1000), "48 MB body accepted, limit is 4 MB");
		}
		check(server.requestCount.get() == 0, "request above the limit delivered");
		server.checkAlive();
	}

	private static void manyRequestsOnOneStream() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] request = frame(HEADERS, END_HEADERS, 1, get("/"));
			flood(peer, 500, i -> request);
			Thread.sleep(300);
			check(server.requestCount.get() <= 1, server.requestCount.get() + " requests executed on a single stream");
		}
		server.checkAlive();
	}

	private static void slowloris() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(Socket silent = new Socket("127.0.0.1", server.port); RawHttp2Peer partial = RawHttp2Peer.open(server.port);
				RawHttp2Peer body = RawHttp2Peer.open(server.port)) {
			partial.write(new byte[] { 0, 0, 50, 1 }); // beginning of a frame
			body.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "10")));
			check(partial.isClosedWithin(4000), "connection with an unfinished frame never closed");
			check(body.isClosedWithin(4000), "connection with an unfinished body never closed");
			check(new RawHttp2Peer(silent).isClosedWithin(4000), "silent connection never closed");
		}
		server.checkAlive();
	}

	private static void connectionFlood() throws Exception {
		EchoServer server = new EchoServer("plain");
		List<RawHttp2Peer> peers = new ArrayList<>();
		for(int i = 0; i < 80; i++) { peers.add(new RawHttp2Peer(new Socket("127.0.0.1", server.port))); }
		int nRefused = 0;
		for(int i = 60; i < 80; i++) { if(peers.get(i).isClosedWithin(300)) { nRefused++; } }
		for(RawHttp2Peer peer : peers) { peer.close(); }
		Thread.sleep(300);
		check(nRefused == 20, "connections above the limit of 50 accepted");
		server.checkAlive(); // slots are released
	}

	private static void s3lAllocation() throws Exception {
		EchoServer server = new EchoServer("s3l");
		long before = usedMemoryMB();
		List<Socket> sockets = new ArrayList<>();
		for(int i = 0; i < 8; i++) { sockets.add(new Socket("127.0.0.1", server.port)); }
		Thread.sleep(500);
		long delta = usedMemoryMB() - before;
		/* DATA chunk frame declaring 512 MB, without knowing the key */
		byte[] header = new byte[2 + 18];
		header[0] = 0x27;
		header[4] = 0x20;
		sockets.get(0).getOutputStream().write(header);
		boolean isClosed = new RawHttp2Peer(sockets.get(0)).isClosedWithin(1000);
		/* the loop must still accept */
		Socket last = new Socket("127.0.0.1", server.port);
		last.getOutputStream().write(new byte[] { 0x01, 0x00 });
		boolean isAlive = new RawHttp2Peer(last).isClosedWithin(1000);
		last.close();
		for(Socket socket : sockets) { socket.close(); }
		check(delta < 50, "8 connections without the key hold " + delta + " MB");
		check(isClosed, "512 MB chunk announced without the key: connection kept");
		check(isAlive, "S3L server does not react any more");
	}

	/* </attacks> */


	/* <legitimate traffic> */

	/** more requests than the concurrency limit, and than the slots of the HPACK table */
	private static void okSequentialRequests() throws Exception {
		EchoServer server = new EchoServer("plain");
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

	private static void okMultiFrameBody(boolean isTls) throws Exception {
		EchoServer server = new EchoServer(isTls ? "tls" : "plain");
		Socket socket = isTls ? trustAll().getSocketFactory().createSocket("127.0.0.1", server.port) : new Socket("127.0.0.1", server.port);
		if(isTls) {
			/* the server refuses larger records (StdSslConnection.TARGET_PACKET_SIZE) */
			javax.net.ssl.SSLSocket sslSocket = (javax.net.ssl.SSLSocket) socket;
			javax.net.ssl.SSLParameters parameters = sslSocket.getSSLParameters();
			parameters.setMaximumPacketSize(4096);
			sslSocket.setSSLParameters(parameters);
		}
		try(RawHttp2Peer peer = new RawHttp2Peer(socket)) {
			peer.handshake();
			byte[] content = new byte[60000];
			for(int i = 0; i < content.length; i++) { content[i] = (byte) (i * 31 + (i >> 8)); }
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-length", "60000")));
			java.io.ByteArrayOutputStream frames = new java.io.ByteArrayOutputStream();
			for(int i = 0; i < 60000; i += 15000) {
				frames.writeBytes(frame(DATA, i == 45000 ? END_STREAM : 0, 1, Arrays.copyOfRange(content, i, i + 15000)));
			}
			peer.write(frames.toByteArray());
			byte[] body = peer.readBody(1, 3000);
			check(body != null, "upload of 60000 bytes refused");
			check(Arrays.equals(server.lastBody, content), "body altered: " + server.lastBody.length + " bytes delivered instead of 60000");
		}
		catch(java.net.SocketTimeoutException e) { throw new AssertionError("upload of 60000 bytes never answered"); }
	}

	/** bodies already delivered, to an application which has not answered yet */
	private static void unansweredBodies() throws Exception {
		EchoServer server = new EchoServer("plain");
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

	/** client which respects the flow control windows, as real ones do */
	private static void okLargeUpload() throws Exception {
		EchoServer server = new EchoServer("plain");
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
						int increment = java.nio.ByteBuffer.wrap(f.payload).getInt();
						if(f.stream == 0) { connectionWindow += increment; } else { streamWindow += increment; }
					}
				}
			}
			byte[] body = peer.readBody(1, 2000);
			check(body != null && new String(body).startsWith("ok:1000000:"), "wrong answer");
		}
		catch(java.net.SocketTimeoutException e) { throw new AssertionError("upload stalled"); }
	}

	private static void okBodyWithoutContentLength() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			peer.write(frame(HEADERS, END_HEADERS, 1, post("/", "content-type", "text/plain")));
			peer.write(frame(DATA, 0, 1, new byte[100]), frame(DATA, END_STREAM, 1, new byte[20]));
			byte[] body = peer.readBody(1, 1000);
			check(body != null && new String(body).startsWith("ok:120"), "wrong body");
		}
		catch(java.net.SocketTimeoutException e) { throw new AssertionError("never answered"); }
	}

	private static void okTrailingEmptyData() throws Exception {
		EchoServer server = new EchoServer("plain");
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

	private static void okSplitHeaderBlock() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			byte[] block = get("/", "x-test", "split-in-the-middle");
			int cut = block.length - 8; // within the value
			peer.write(frame(HEADERS, END_STREAM, 1, Arrays.copyOf(block, cut)),
					frame(CONTINUATION, END_HEADERS, 1, Arrays.copyOfRange(block, cut, block.length)));
			byte[] body = peer.readBody(1, 1000);
			check(body != null && new String(body).equals("ok:0:split-in-the-middle"), "header block over two frames not understood");
		}
		catch(java.net.SocketTimeoutException e) { throw new AssertionError("never answered"); }
	}

	/** sessions of the upper layers live on the connection: idle does not mean abusive */
	private static void okIdleConnectionIsKept() throws Exception {
		EchoServer server = new EchoServer("plain");
		try(RawHttp2Peer peer = RawHttp2Peer.open(server.port)) {
			for(int id = 1; id <= 3; id += 2) {
				peer.write(frame(HEADERS, END_HEADERS | END_STREAM, id, get("/")));
				check(peer.readBody(id, 1000) != null, "idle connection closed");
				Thread.sleep(3000);
			}
		}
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

	/* </legitimate traffic> */
}
