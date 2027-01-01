package com.s8.core.web.helium.http2.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.std.InternalMessage;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_WINDOW_UPDATE;
import com.s8.core.web.helium.http2.std.streams.HTTP2_StreamState;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.WARNING;


/**
 * <h1>Http2ClientConnection</h1>
 * <p>
 * Client-side HTTP/2 connection. It specializes the shared
 * {@link StdHttp2Connection} (constructed in client mode: preface sent,
 * SETTINGS exchanged, frames parsed by the shared inbound/outbound) and adds
 * what a client needs and the shared class lacks:
 * </p>
 * <ul>
 * <li><b>Client streams</b>: {@link #getStream(int)} and
 * {@link #removeStream(int)} are overridden to manage
 * {@link Http2ClientStream}s in a thread-safe map, so that the shared frame
 * receivers (which call {@code connection.getStream(id)}) transparently feed
 * client streams. {@link #openStream()} allocates odd identifiers in
 * increasing order (RFC 7540 §5.1.1).</li>
 * <li><b>Termination</b>: a transport-level interruption (remote closure, I/O
 * failure, SSL close_notify...) reaches the connection through the
 * {@code HeConnectionHandler} contract, {@link #onClosed(HeEvent)}. It is
 * overridden to terminate the connection: pending streams are aborted and the
 * {@link Http2ClientController#onClosed(HeEvent)} callback fires exactly once.
 * {@link #onHttp2InitiatedClosure(HeEvent)} (local closing, GOAWAY, protocol error) goes through the
 * same path.</li>
 * </ul>
 *
 * <h2>Threading</h2>
 * <p>
 * {@link #openStream()}, {@link #send}, {@link #onHttp2InitiatedClosure(HeEvent)} and the accessors are
 * thread-safe. Frame processing and {@link #onClosed(HeEvent)} are
 * ENDPOINT OPERATED by the transport selector loop.
 * </p>
 *
 * @author pc
 */
public class Http2ClientConnection extends StdHttp2Connection {


	/**
	 * Stream identifier never allocated: the shared {@code ReceiveFrame_DATA}
	 * treats a DATA frame on stream {@code 0x00f} as a connection error (typo
	 * for {@code 0x0}). See {@link #openStream()}.
	 */
	public final static int AVOIDED_STREAM_IDENTIFIER = 0x00f;

	private final HeConnection transport;

	private final Map<Integer, Http2ClientStream> streams = new ConcurrentHashMap<>();

	/**
	 * next client-initiated stream identifier (odd, increasing)
	 */
	private final AtomicInteger nextStreamIdentifier = new AtomicInteger(1);

	private final AtomicBoolean isClosed = new AtomicBoolean(false);

	private Http2ClientController clientController;

	private final Object sendingLock = new Object();


	/**
	 * @param transport     the transport connection (Rx, or SSL over Rx)
	 * @param name          the endpoint name (for logs)
	 * @param configuration the HTTP/2 layer configuration
	 */
	public Http2ClientConnection(HeConnection transport, String name, Http2Configuration configuration) {
		super(transport, name, false /* client side */, configuration);
		this.transport = transport;
	}


	/**
	 * Bind the controller. A {@link Http2ClientController} is remembered to
	 * receive the {@code onClosed} event; any other controller type is accepted
	 * (shared behaviour) but will not be notified of termination.
	 */
	@Override
	public void bind(StdHttp2ConnectionController controller) {
		if(controller instanceof Http2ClientController) {
			this.clientController = (Http2ClientController) controller;
		}
		super.bind(controller);
	}


	/* <streams> */

	/**
	 * @return the client stream with the given identifier, or null if the server
	 *         refers to a stream which is already closed (or which never existed)
	 */
	@Override
	public Http2ClientStream getStream(int identifier) {
		return streams.get(identifier);
	}


	/**
	 * A request goes on being sent after its stream has been closed by an early
	 * response.
	 */
	@Override
	public boolean isStreamDropped(int identifier) {
		return false;
	}


	@Override
	public void onEndOfStreamSent(int identifier) {
		/* a client stream is closed by the response */
	}


	@Override
	public int onHeadersReceived(int identifier, List<Http2RequestHeader> headers, boolean isEndOfStream) {
		Http2ClientStream stream = getStream(identifier);
		if(stream == null) { return InternalMessage.OK; }
		int result = stream.pushHeaders(headers);
		return result == InternalMessage.OK && isEndOfStream ? stream.remoteClose() : result;
	}


	@Override
	public int onDataReceived(int identifier, LinkedBytes fragment, int payloadLength, boolean isEndOfStream) {
		Http2ClientStream stream = getStream(identifier);
		if(stream == null) {
			/* ignored, but the window of the connection is shared with the other streams */
			if(payloadLength > 0) {
				outbound.pushOp(new SendFrame_WINDOW_UPDATE(outbound, Http2Stream.CONNECTION_LEVEL_ID, payloadLength));
			}
			return InternalMessage.OK;
		}
		int result = stream.pushData(fragment);
		return result == InternalMessage.OK && isEndOfStream ? stream.remoteClose() : result;
	}


	@Override
	public void removeStream(int identifier) {
		streams.remove(identifier);
	}


	/**
	 * <p>
	 * Thread-safe. Allocate a new client-initiated stream (odd identifier,
	 * greater than all previous ones), in {@code OPEN} state.
	 * </p>
	 *
	 * @return the new stream
	 * @throws IllegalStateException if the connection is closed
	 */
	public Http2ClientStream openStream() {
		if(isClosed.get()) {
			throw new IllegalStateException("[Http2ClientConnection] connection is closed");
		}
		int identifier = nextStreamIdentifier.getAndAdd(2);
		/*
		 * WORKAROUND (shared receivers): ReceiveFrame_DATA rejects any DATA frame
		 * carried by stream 0x00f (typo for 0x0, the connection-level identifier)
		 * with a connection error, on both ends of the connection. Stream 15 is
		 * therefore never used by this client (RFC 7540 only requires identifiers
		 * to be odd and increasing, skipping one is legal).
		 */
		if(identifier == AVOIDED_STREAM_IDENTIFIER) { identifier = nextStreamIdentifier.getAndAdd(2); }
		Http2ClientStream stream = new Http2ClientStream(this, identifier, inbound.settings.getInitialWindowSize());
		stream.setState(HTTP2_StreamState.OPEN);
		streams.put(identifier, stream);
		return stream;
	}


	/**
	 * <p>
	 * Thread-safe convenience: open a stream and send a request on it.
	 * </p>
	 *
	 * @param request the request
	 * @param handler the response handler
	 * @return the stream used
	 */
	public Http2ClientStream send(Http2ClientRequest request, Http2ResponseHandler handler) {
		/*
		 * Requests must be sent in the order of their identifiers: a server closes the
		 * connection otherwise (RFC 7540/5.1.1)
		 */
		synchronized (sendingLock) {
			Http2ClientStream stream = openStream();
			stream.send(request, handler);
			return stream;
		}
	}


	/**
	 * @return the number of streams currently registered (awaiting a response)
	 */
	public int getStreamCount() {
		return streams.size();
	}

	/* </streams> */


	/**
	 * @return the transport connection this HTTP/2 connection runs on
	 */
	public HeConnection getTransport() {
		return transport;
	}


	/**
	 * <p>
	 * ENDPOINT OPERATED. The transport was interrupted (see {@link HeEvent}:
	 * remote closure, read/write/connect failure, SSL close_notify or engine
	 * failure) and <b>has already closed at its level</b>. The connection is
	 * terminated without closing the transport again: pending streams are
	 * aborted and {@link Http2ClientController#onClosed(HeEvent)} fires once.
	 * A controller that is not an {@link Http2ClientController} gets the shared
	 * forwarding instead.
	 * </p>
	 *
	 * @param event the interruption event reported by the transport
	 */
	@Override
	public void onClosed(HeEvent event) {
		/* shared forwarding only for a non-client controller: terminate() notifies a client controller */
		if(clientController == null) { super.onClosed(event); }
		terminate(event, false);
	}


	/**
	 * <p>
	 * Thread-safe. Close the connection: the transport is closed, all pending
	 * streams are aborted and the controller is notified. Idempotent. Also
	 * reached from the shared inbound/outbound on protocol errors and GOAWAY.
	 * </p>
	 */
	@Override
	public void onHttp2InitiatedClosure(HeEvent event) {
		terminate(event, true);
	}


	/**
	 * @return true once the connection has been terminated
	 */
	public boolean isClosed() {
		return isClosed.get();
	}


	/**
	 * Terminate once: optionally close the transport, abort every pending
	 * stream, notify the client controller (the only notification it gets).
	 *
	 * @param event            cause of the termination
	 * @param isClosingTransport false when the transport already closed itself
	 *                         (interruption), true for a local closing
	 */
	private void terminate(HeEvent event, boolean isClosingTransport) {
		if(isClosed.compareAndSet(false, true)) {
			if(HTTP2_isVerbose()) {
				System.out.println("[Http2ClientConnection] terminated: " + event);
				LOG.record(DEBUG, Http2ClientConnection.class, null, "Http2ClientConnection", "terminated: " + event);
			}
			if(isClosingTransport) {
				/* close() closes the transport without notifying the controller: terminate() notifies it once, below */
				try { super.close(); }
				catch (Exception exception) {
					exception.printStackTrace();
					LOG.record(WARNING, Http2ClientConnection.class, null, "Http2ClientConnection", "Failed to close transport", LOG.format(exception));
				}
				catch (Error error) {
					error.printStackTrace();
					LOG.record(WARNING, Http2ClientConnection.class, null, "Http2ClientConnection", "Failed to close transport", LOG.format(error));
				}
			}

			List<Http2ClientStream> pending = new ArrayList<>(streams.values());
			streams.clear();
			for(Http2ClientStream stream : pending) { stream.abort(event.name()); }

			Http2ClientController controller = clientController;
			if(controller != null) {
				try { controller.onClosed(event); }
				catch (Exception exception) {
					exception.printStackTrace();
					LOG.record(WARNING, Http2ClientConnection.class, null, "Http2ClientConnection", "Controller onClosed failed", LOG.format(exception));
				}
				catch (Error error) {
					error.printStackTrace();
					LOG.record(WARNING, Http2ClientConnection.class, null, "Http2ClientConnection", "Controller onClosed failed", LOG.format(error));
				}
			}
		}
	}

}
