package com.s8.core.web.helium.tests.http2.router;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.http2.HTTP2_Client;
import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.client.Http2ClientConnection;
import com.s8.core.web.helium.http2.client.Http2ClientController;
import com.s8.core.web.helium.http2.client.Http2ClientRequest;
import com.s8.core.web.helium.http2.client.Http2ClientResponse;
import com.s8.core.web.helium.http2.client.Http2ResponseHandler;


/**
 * <h1>SourceClientDriver</h1>
 * <p>
 * Test fixture driving an {@link HTTP2_Client} as the <i>source</i> of a
 * router scenario: opens {@code nConnections} connections towards the router
 * (or directly towards a server), issues on each of them a mix of concurrent
 * GET, POST and large-GET requests, waits for all responses, and verifies them
 * against the {@link TargetEchoServer} contract.
 * </p>
 */
public class SourceClientDriver {


	public final static int LARGE_SIZE = 200_000;

	private final HTTP2_Client client;

	private final String host;

	private final int port;

	public final AtomicInteger failures = new AtomicInteger();

	public final AtomicInteger closedConnections = new AtomicInteger();

	public final List<String> errors = new CopyOnWriteArrayList<>();

	/** connections opened by {@link #run}, for {@link #closeAll()} */
	private final List<Http2ClientConnection> connections = new CopyOnWriteArrayList<>();


	/**
	 * @param client the HTTP/2 client (already started)
	 * @param host   the host to connect to (router or server)
	 * @param port   the port to connect to
	 */
	public SourceClientDriver(HTTP2_Client client, String host, int port) {
		this.client = client;
		this.host = host;
		this.port = port;
	}


	/**
	 * <p>
	 * Close every connection opened by {@link #run}: the peer (router or server)
	 * sees a remote closure on each of them. Used to verify closure propagation
	 * (router: front interruption closes the mirroring back connection).
	 * </p>
	 */
	public void closeAll() {
		for(Http2ClientConnection connection : connections) { connection.onHttp2InitiatedClosure(HeEvent.RX_ENDPOINT_SHUT_DOWN); }
	}


	/**
	 * Run the scenario.
	 *
	 * @param nConnections        number of connections to open
	 * @param nRoundsPerConnection number of rounds (each round = 1 GET + 1 POST
	 *                            + 1 large GET, issued concurrently)
	 * @param timeoutSeconds      maximum wait for all responses
	 * @return true if every response arrived and was correct
	 */
	public boolean run(int nConnections, int nRoundsPerConnection, int timeoutSeconds) throws Exception {
		int nRequests = nConnections * nRoundsPerConnection * 3;
		CountDownLatch latch = new CountDownLatch(nRequests);

		Http2ClientConnection[] connections = new Http2ClientConnection[nConnections];
		for(int c = 0; c < nConnections; c++) {
			connections[c] = client.connect(host, port, new Http2ClientController() {
				@Override
				public void onClosed(HeEvent event) {
					closedConnections.incrementAndGet();
				}
			});
			this.connections.add(connections[c]);
		}

		for(int c = 0; c < nConnections; c++) {
			Http2ClientConnection connection = connections[c];
			for(int r = 0; r < nRoundsPerConnection; r++) {
				String tag = "c" + c + "r" + r;

				/* GET */
				Http2ClientRequest get = new Http2ClientRequest(HTTP2_Method.GET, "https", host + ":" + port, "/hello/" + tag);
				get.appendHeader("x-test", tag);
				get.appendHeader("user-agent", "helium-test");
				connection.send(get, expecting("echo:GET:/hello/" + tag + ":" + tag + ":", latch, tag + "-GET"));

				/* POST with body */
				String payload = "payload-" + tag + "-" + "0123456789".repeat(50);
				Http2ClientRequest post = new Http2ClientRequest(HTTP2_Method.POST, "https", host + ":" + port, "/submit/" + tag);
				post.appendHeader("x-test", tag);
				post.appendHeader("content-type", "text/plain");
				post.setBody(new LinkedBytes(payload.getBytes(StandardCharsets.UTF_8)));
				connection.send(post, expecting("echo:POST:/submit/" + tag + ":" + tag + ":" + payload, latch, tag + "-POST"));

				/* large GET (> initial flow-control window) */
				Http2ClientRequest large = new Http2ClientRequest(HTTP2_Method.GET, "https", host + ":" + port, "/large/" + LARGE_SIZE);
				connection.send(large, new Http2ResponseHandler() {
					@Override
					public void onResponse(Http2ClientResponse response) {
						try {
							if(response.getStatus() != 200) {
								fail(tag + "-LARGE: status " + response.getStatus());
							}
							else if(!Arrays.equals(response.getBodyBytes(), TargetEchoServer.pattern(LARGE_SIZE))) {
								fail(tag + "-LARGE: body mismatch (" + response.getBodyLength() + " bytes)");
							}
						}
						finally { latch.countDown(); }
					}
					@Override
					public void onAborted(String cause) {
						fail(tag + "-LARGE: aborted: " + cause);
						latch.countDown();
					}
				});
			}
		}

		boolean isComplete = latch.await(timeoutSeconds, TimeUnit.SECONDS);
		if(!isComplete) {
			fail("timeout: " + latch.getCount() + " responses missing out of " + nRequests);
		}
		return isComplete && failures.get() == 0;
	}


	private Http2ResponseHandler expecting(String expectedBody, CountDownLatch latch, String label) {
		return new Http2ResponseHandler() {
			@Override
			public void onResponse(Http2ClientResponse response) {
				try {
					if(response.getStatus() != 200) {
						fail(label + ": status " + response.getStatus() + " body=" + response.getBodyText());
					}
					else if(!expectedBody.equals(response.getBodyText())) {
						fail(label + ": body mismatch, got '" + response.getBodyText() + "'");
					}
					else if(!"target-echo".equals(response.getHeaderValue("server"))) {
						fail(label + ": server header missing");
					}
				}
				finally { latch.countDown(); }
			}
			@Override
			public void onAborted(String cause) {
				fail(label + ": aborted: " + cause);
				latch.countDown();
			}
		};
	}


	private void fail(String message) {
		failures.incrementAndGet();
		errors.add(message);
		System.err.println("[SourceClientDriver] FAIL " + message);
	}


	/**
	 * @return an unmodifiable view of the recorded errors
	 */
	public List<String> getErrors() {
		return Collections.unmodifiableList(errors);
	}
}
