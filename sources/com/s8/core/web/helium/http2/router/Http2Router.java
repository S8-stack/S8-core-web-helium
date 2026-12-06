package com.s8.core.web.helium.http2.router;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;
import static com.s8.api.log.S8LogEntryNature.INFO;
import static com.s8.api.log.S8LogEntryNature.WARNING;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Client;
import com.s8.core.web.helium.http2.HTTP2_Server;
import com.s8.core.web.helium.http2.client.Http2ClientConnection;
import com.s8.core.web.helium.http2.client.Http2ClientController;
import com.s8.core.web.helium.http2.client.Http2ClientRequest;
import com.s8.core.web.helium.http2.client.Http2ClientResponse;
import com.s8.core.web.helium.http2.client.Http2HeaderFields;
import com.s8.core.web.helium.http2.client.Http2ResponseHandler;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;


/**
 * <h1>Http2Router</h1>
 * <p>
 * HTTP/2 reverse proxy: an {@link HTTP2_Server} on the <b>front</b> side
 * (facing source clients, usually over SSL) coupled with an
 * {@link HTTP2_Client} on the <b>back</b> side (facing one target server,
 * usually directly over Rx on a LAN link). Every request received on a front connection
 * is forwarded on the back connection mirroring it, and the target's response
 * is relayed back on the same front stream.
 * </p>
 *
 * <h2>Connection mirroring</h2>
 * <p>
 * The router mimics its inputs: when a front connection is accepted (the
 * front controller is bound), exactly one back connection is opened towards
 * the target. Requests of a front connection always travel on its own back
 * connection, so the target sees as many connections as the router does, with
 * the same stream concurrency per connection. When the back connection
 * terminates, the front connection is closed so the source client re-connects
 * (and a fresh back connection is opened).
 * </p>
 *
 * <p>
 * Closing is mirrored too: when a front connection is interrupted (source
 * closed, I/O failure, SSL close_notify), the front controller receives
 * {@code onInterrupted(HeEvent)} and closes its back connection, so the target
 * sees the closure. Requests still pending on that back connection are
 * aborted; their 502 responses target a front connection that is gone and are
 * dropped by the transport.
 * </p>
 *
 * <h2>Header handling (RFC 7540 §8.1.2, RFC 7230 §5.7.1)</h2>
 * <ul>
 * <li>request headers are forwarded in order (pseudo-headers first);
 * connection-specific headers (connection, keep-alive, proxy-connection,
 * transfer-encoding, upgrade, te) are dropped;</li>
 * <li>{@code :authority} is forwarded unchanged (transparent proxy);</li>
 * <li>request bodies are forwarded as received (the {@code content-length}
 * header, required by the shared server-side stream to detect the end of the
 * body, is forwarded with the request);</li>
 * <li>response headers are relayed in order with the same filtering; the
 * response body is relayed as received. Since the shared response encoder
 * requires a body, an empty body is relayed as a zero-length DATA frame.</li>
 * <li>when the target cannot be reached or aborts a stream, a
 * {@code 502 Bad Gateway} response is produced.</li>
 * </ul>
 *
 * <h2>Threading</h2>
 * <p>
 * Front events run on the front transport loop; back events (responses) run
 * on the back client loop. Responses are relayed from the back loop thread by
 * queueing on the front connection outbound, which is thread-safe.
 * </p>
 *
 * @author pc
 */
public class Http2Router {


	private final HTTP2_Server frontServer;

	private final HTTP2_Client backClient;

	private final String targetHost;

	private final int targetPort;

	private final boolean isVerbose;

	/* <counters> */
	private final AtomicInteger frontConnectionCount = new AtomicInteger();
	private final AtomicInteger frontInterruptedCount = new AtomicInteger();
	private final AtomicInteger backConnectionCount = new AtomicInteger();
	private final AtomicInteger backConnectFailureCount = new AtomicInteger();
	private final AtomicInteger backClosedCount = new AtomicInteger();
	private final AtomicInteger forwardedRequestCount = new AtomicInteger();
	private final AtomicInteger relayedResponseCount = new AtomicInteger();
	private final AtomicInteger gatewayErrorCount = new AtomicInteger();
	/* </counters> */


	/**
	 * <p>
	 * Build the router.
	 * </p>
	 *
	 * @param frontTransport     the front transport server endpoint (an
	 *                           {@code SslServer} over an {@code StdRxServer},
	 *                           or the {@code StdRxServer} itself for an
	 *                           un-encrypted front); the router installs the
	 *                           HTTP/2 server on it
	 * @param frontConfiguration the front web configuration (HTTP/2 layer
	 *                           settings)
	 * @param backClient         the HTTP/2 client used to reach the target
	 *                           (already layered over its transport)
	 * @param targetHost         the target host
	 * @param targetPort         the target port
	 * @throws Exception if the HTTP/2 server cannot be created
	 */
	public Http2Router(HeEndpoint frontTransport, HeWebConfiguration frontConfiguration,
			HTTP2_Client backClient, String targetHost, int targetPort) throws Exception {
		super();
		this.backClient = backClient;
		this.targetHost = targetHost;
		this.targetPort = targetPort;
		this.isVerbose = frontConfiguration.http2Layer.isHTTP2Verbose;

		this.frontServer = new HTTP2_Server(frontTransport, frontConfiguration) {
			@Override
			public StdHttp2ConnectionController createHttp2Controller() {
				return new FrontController();
			}
		};
	}


	/**
	 * Start the back client, then the front server.
	 */
	public void start() throws Exception {
		backClient.start();
		frontServer.start();
	}


	/**
	 * Stop the front server (the event fires when its transport is down) and
	 * the back client.
	 */
	public void stop(SiEventListener stopping) throws Exception {
		frontServer.stop(stopping);
		backClient.stop(null);
	}


	/* <counters> */

	/** @return number of front connections accepted so far */
	public int getFrontConnectionCount() { return frontConnectionCount.get(); }

	/** @return number of front connections interrupted by the source or the network */
	public int getFrontInterruptedCount() { return frontInterruptedCount.get(); }

	/** @return number of back connections successfully initiated so far */
	public int getBackConnectionCount() { return backConnectionCount.get(); }

	/** @return number of back connections that could not be initiated */
	public int getBackConnectFailureCount() { return backConnectFailureCount.get(); }

	/** @return number of back connections terminated so far */
	public int getBackClosedCount() { return backClosedCount.get(); }

	/** @return number of requests forwarded to the target */
	public int getForwardedRequestCount() { return forwardedRequestCount.get(); }

	/** @return number of target responses relayed to sources */
	public int getRelayedResponseCount() { return relayedResponseCount.get(); }

	/** @return number of 502 responses produced */
	public int getGatewayErrorCount() { return gatewayErrorCount.get(); }

	/* </counters> */


	/**
	 * <h1>FrontController</h1>
	 * <p>
	 * Controller of one front connection. Opens the mirroring back connection
	 * when bound and forwards every request it receives on it.
	 * </p>
	 */
	private class FrontController extends StdHttp2ConnectionController {

		private Http2ClientConnection back;

		/**
		 * set on the first closure: the mirroring back controller closes this
		 * front connection again when the back connection ends, which must not
		 * count (nor close the back) twice
		 */
		private final AtomicBoolean isClosed = new AtomicBoolean(false);


		/**
		 * ENDPOINT OPERATED (front loop). Open the mirroring back connection.
		 */
		@Override
		public void onBound() {
			frontConnectionCount.incrementAndGet();
			try {
				back = backClient.connect(targetHost, targetPort, new BackController(this));
				backConnectionCount.incrementAndGet();
				if(isVerbose) {
					System.out.println("[Http2Router] front connection #" + frontConnectionCount.get()
					+ " mirrored by back connection #" + backConnectionCount.get());
					LOG.record(INFO, Http2Router.class, null, "Http2Router",
					"front connection #" + frontConnectionCount.get() + " mirrored by back connection #" + backConnectionCount.get());
				}
			}
			catch (IOException e) {
				backConnectFailureCount.incrementAndGet();
				back = null;
				System.err.println("[Http2Router] Failed to open back connection: " + e.getMessage());
				LOG.record(EXCEPTION, Http2Router.class, null, "Http2Router", "Failed to open back connection: " + e.getMessage(), LOG.format(e));
			} 
			catch (HeException e) {
				backConnectFailureCount.incrementAndGet();
				back = null;
				System.err.println("[Http2Router] Failed to open back connection: " + e.getMessage());
				LOG.record(EXCEPTION, Http2Router.class, null, "Http2Router", "Failed to open back connection: " + e.getMessage(), LOG.format(e));
			}
		}


		@Override
		public void initialize() {
			/* nothing */
		}


		/**
		 * ENDPOINT OPERATED (front loop). Forward the request on the back
		 * connection; relay the response (or a 502) on the front stream.
		 */
		@Override
		public void onMessageReceived(Http2Request request) {
			Http2ClientConnection backConnection = back;
			if(backConnection == null || backConnection.isClosed()) {
				respondGatewayError(request, "no back connection");
				return;
			}

			Http2ClientRequest forwarded = new Http2ClientRequest();
			for(Http2RequestHeader header : request.headers) {
				String name = header.getName();
				if(Http2HeaderFields.isHopByHop(name)) { continue; }
				forwarded.appendHeader(Http2HeaderFields.resolve(name), header.value);
			}
			LinkedBytes body = request.getDataFragmentHead();
			if(body != null) { forwarded.setBody(body); }

			forwardedRequestCount.incrementAndGet();
			if(isVerbose) {
				System.out.println("[Http2Router] forwarding front stream-id=" + request.stream.getIdentifier()
				+ " " + request.getMethod() + " " + request.getPath());
				LOG.record(DEBUG, Http2Router.class, null, "Http2Router",
				"forwarding front stream-id=" + request.stream.getIdentifier() + " " + request.getMethod() + " " + request.getPath());
			}

			try {
				backConnection.send(forwarded, new Http2ResponseHandler() {

					@Override
					public void onResponse(Http2ClientResponse response) {
						relay(request, response);
					}

					@Override
					public void onAborted(String cause) {
						respondGatewayError(request, cause);
					}
				});
			}
			catch (IllegalStateException e) {
				respondGatewayError(request, e.getMessage());
			}
		}


		/**
		 * ENDPOINT OPERATED (back loop). Relay a target response on the front
		 * stream.
		 */
		private void relay(Http2Request request, Http2ClientResponse backResponse) {
			Http2Response response = request.respond();
			for(Http2RequestHeader header : backResponse.getHeaders()) {
				String name = header.getName();
				if(Http2HeaderFields.isHopByHop(name)) { continue; }
				response.appendHeader(Http2HeaderFields.resolve(name), header.value);
			}
			LinkedBytes body = backResponse.getBody();
			/* shared response encoder requires a (possibly empty) body */
			response.appendDataFragment(body != null ? body : new LinkedBytes(new byte[0]));
			relayedResponseCount.incrementAndGet();
			if(isVerbose) {
				System.out.println("[Http2Router] relaying response status=" + backResponse.getStatus()
				+ " (" + backResponse.getBodyLength() + " bytes) on front stream-id=" + request.stream.getIdentifier());
				LOG.record(DEBUG, Http2Router.class, null, "Http2Router",
				"relaying response status=" + backResponse.getStatus()
				+ " (" + backResponse.getBodyLength() + " bytes) on front stream-id=" + request.stream.getIdentifier());
			}
			response.send();
		}


		/**
		 * Produce a {@code 502 Bad Gateway} response on the front stream.
		 */
		private void respondGatewayError(Http2Request request, String cause) {
			gatewayErrorCount.incrementAndGet();
			if(isVerbose) {
				System.out.println("[Http2Router] 502 on front stream-id=" + request.stream.getIdentifier() + ": " + cause);
				LOG.record(WARNING, Http2Router.class, null, "Http2Router", "502 on front stream-id=" + request.stream.getIdentifier() + ": " + cause);
			}
			byte[] bytes = ("Bad Gateway: " + cause).getBytes();
			Http2Response response = request.respond();
			response.appendHeader(Http2HeaderField.STATUS, "502");
			response.appendHeader(Http2HeaderField.CONTENT_TYPE, "text/plain");
			response.appendHeader(Http2HeaderField.CONTENT_LENGTH, Integer.toString(bytes.length));
			response.appendDataFragment(new LinkedBytes(bytes));
			response.send();
		}



		/**
		 * ENDPOINT OPERATED (front loop). The front connection was interrupted
		 * (source closed, I/O failure, SSL close_notify) and the front transport
		 * has already closed at its level. Mirroring in the closing direction:
		 * the back connection is closed so the target sees the closure too.
		 * Streams still pending on it are aborted; their 502 handlers produce a
		 * response on the gone front connection, which the transport drops.
		 */
		@Override
		public void onClosed(HeEvent event) {
			if(!isClosed.compareAndSet(false, true)) { return; }
			frontInterruptedCount.incrementAndGet();
			if(isVerbose) {
				System.out.println("[Http2Router] front connection interrupted (" + event + "), closing back connection");
				LOG.record(INFO, Http2Router.class, null, "Http2Router", "front connection interrupted (" + event + "), closing back connection");
			}
			Http2ClientConnection backConnection = back;
			if(backConnection != null && !backConnection.isClosed()) { backConnection.onHttp2InitiatedClosure(event); }
		}
	}


	/**
	 * <h1>BackController</h1>
	 * <p>
	 * Controller of one back connection: when it terminates, the front
	 * connection that spawned it is closed so the source client re-connects.
	 * Pending streams have already been aborted (502 produced by their
	 * handlers).
	 * </p>
	 */
	private class BackController extends Http2ClientController {

		private final FrontController front;

		BackController(FrontController front) {
			this.front = front;
		}

		@Override
		public void onClosed(HeEvent event) {
			backClosedCount.incrementAndGet();
			if(isVerbose) {
				System.out.println("[Http2Router] back connection closed (" + event + "), closing front connection");
				LOG.record(INFO, Http2Router.class, null, "Http2Router", "back connection closed (" + event + "), closing front connection");
			}
			if(front.connection != null && !front.isClosed.get()) { front.connection.onHttp2InitiatedClosure(event); }
		}


	}
}
