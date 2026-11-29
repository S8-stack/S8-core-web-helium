package com.s8.core.web.helium.tests.http2.router;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Server;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;
import com.s8.core.web.helium.rx.std.StdRxServer;


/**
 * <h1>TargetEchoServer</h1>
 * <p>
 * Test fixture: an HTTP/2 server sitting directly on the Rx (un-encrypted) TCP transport,
 * acting as the destination behind the router. It answers:
 * </p>
 * <ul>
 * <li>{@code GET /large/<n>} with a {@code 200} and an {@code n}-byte body
 * made of a repeating pattern (exercises flow control when n &gt; 65,535);</li>
 * <li>any other request with a {@code 200} and a text body echoing the method,
 * the path, the {@code x-test} header and the request body (UTF-8).</li>
 * </ul>
 * <p>
 * It counts connections (controllers bound) and requests so tests can check
 * connection mirroring.
 * </p>
 */
public class TargetEchoServer {


	public final AtomicInteger connectionCount = new AtomicInteger();

	public final AtomicInteger requestCount = new AtomicInteger();

	/** number of connections interrupted (closed by the client or the network) */
	public final AtomicInteger interruptedCount = new AtomicInteger();

	private final HTTP2_Server server;


	/**
	 * @param ng        the engine hosting the transport loop
	 * @param port      the listening port
	 * @param isVerbose verbosity of the HTTP/2 layer
	 * @throws Exception if the server cannot be built
	 */
	public TargetEchoServer(SiliconEngine ng, int port, boolean isVerbose) throws Exception {
		HeWebConfiguration config = new HeWebConfiguration();
		config.name = "target";
		config.port = port;
		config.http2Layer.isHTTP2Verbose = isVerbose;

		HeEndpoint rxServer = new StdRxServer(ng, config);

		server = new HTTP2_Server(rxServer, config) {
			@Override
			public StdHttp2ConnectionController createHttp2Controller() {
				connectionCount.incrementAndGet();
				return new StdHttp2ConnectionController() {

					/**
					 * The client connection was interrupted and closed by the
					 * transport: nothing to release on this side, count it.
					 */
					@Override
					public void onInterrupted(HeEvent event) {
						interruptedCount.incrementAndGet();
						if(isVerbose) {
							System.out.println("[TargetEchoServer] connection interrupted: " + event);
						}
					}

					@Override
					public void onBound() { /* nothing */ }

					@Override
					public void initialize() { /* nothing */ }

					@Override
					public void onMessageReceived(Http2Request request) {
						requestCount.incrementAndGet();
						String path = request.getPath();
						byte[] bytes;
						if(path != null && path.startsWith("/large/")) {
							int n = Integer.parseInt(path.substring("/large/".length()));
							bytes = pattern(n);
						}
						else {
							LinkedBytes body = request.getDataFragmentHead();
							String bodyText = body != null ? new String(flatten(body), StandardCharsets.UTF_8) : "";
							String xTest = request.getFirstMatchingHeaderValue("x-test");
							bytes = ("echo:" + request.getMethod() + ":" + path + ":" + xTest + ":" + bodyText)
									.getBytes(StandardCharsets.UTF_8);
						}
						Http2Response response = request.respond();
						response.appendHeader(Http2HeaderField.STATUS, "200");
						response.appendHeader(Http2HeaderField.CONTENT_TYPE, "text/plain");
						response.appendHeader(Http2HeaderField.CONTENT_LENGTH, Integer.toString(bytes.length));
						response.appendHeader(Http2HeaderField.SERVER, "target-echo");
						response.appendDataFragment(new LinkedBytes(bytes));
						response.send();
					}
				};
			}
		};
	}


	/**
	 * Flatten a chain into one array. (The shared {@code LinkedBytes.toByteArray()}
	 * never advances to the next fragment and overflows, so it is not used.)
	 */
	public static byte[] flatten(LinkedBytes chain) {
		int length = (int) chain.getBytecount();
		byte[] bytes = new byte[length];
		int index = 0;
		for(LinkedBytes fragment = chain; fragment != null; fragment = fragment.next) {
			System.arraycopy(fragment.bytes, fragment.offset, bytes, index, fragment.length);
			index += fragment.length;
		}
		return bytes;
	}


	/**
	 * Deterministic byte pattern of the given length.
	 */
	public static byte[] pattern(int n) {
		byte[] bytes = new byte[n];
		for(int i = 0; i < n; i++) { bytes[i] = (byte) ('a' + (i % 26)); }
		return bytes;
	}


	public void start() throws Exception {
		server.start();
	}
}
