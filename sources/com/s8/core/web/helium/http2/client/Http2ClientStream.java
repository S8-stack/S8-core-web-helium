package com.s8.core.web.helium.http2.client;

import static com.s8.core.web.helium.http2.std.InternalMessage.OK;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_WINDOW_UPDATE;
import com.s8.core.web.helium.http2.std.streams.HTTP2_StreamState;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.WARNING;


/**
 * <h1>Http2ClientStream</h1>
 * <p>
 * Client-side HTTP/2 stream: sends one request and receives its response. It
 * specializes the shared {@link Http2Stream}, which implements the
 * <i>server-side</i> reception semantics (a message is fired by heuristics at
 * the end of headers when no body is expected), so that the shared frame
 * receivers ({@code ReceiveFrame_HEADERS}, {@code ReceiveFrame_DATA}, ...) can
 * feed it without being modified.
 * </p>
 *
 * <h2>Reception semantics (RFC 7540 §8.1)</h2>
 * <p>
 * A response is complete when a frame carrying the END_STREAM flag has been
 * received: the shared receivers then call {@link #remoteClose()}. Headers
 * (possibly spread over HEADERS + CONTINUATION frames) are decoded into a
 * {@link Http2ClientResponse} by {@link #pushHeaders}, DATA payloads are
 * appended by {@link #pushData}; {@link #remoteClose()} delivers the response
 * to the {@link Http2ResponseHandler} given at send time, exactly once.
 * </p>
 *
 * <h2>State handling</h2>
 * <p>
 * The shared receivers accept HEADERS only on {@code IDLE}/{@code OPEN} streams
 * and DATA only on {@code OPEN} streams. A client stream that has sent its
 * request with END_STREAM is, protocol-wise, "half-closed (local)", but that
 * state would be rejected by the shared receivers. The visible state is
 * therefore kept at {@code OPEN} while the response is awaited and switched to
 * {@code CLOSED} on remote close.
 * </p>
 *
 * <h2>Flow control (RFC 7540 §6.9)</h2>
 * <p>
 * The shared receivers never credit the peer with WINDOW_UPDATE frames, so a
 * server sending more than the initial window (65,535 bytes) would stall. For
 * every DATA payload received, this stream pushes a WINDOW_UPDATE for the
 * connection (stream 0) and one for itself, each crediting back the payload
 * size, which keeps the server's windows at their initial level.
 * </p>
 *
 * <h2>Threading</h2>
 * <p>
 * {@link #send} is thread-safe (frames are queued on the lock-free outbound
 * queue). All other methods are ENDPOINT OPERATED.
 * </p>
 *
 * @author pc
 */
public class Http2ClientStream extends Http2Stream {


	private final Http2ClientConnection clientConnection;

	private Http2ResponseHandler handler;

	private Http2ClientResponse response;

	/**
	 * set once the handler has been notified (response or abortion)
	 */
	private final AtomicBoolean isTerminated = new AtomicBoolean(false);


	/**
	 * @param connection        the owning client connection
	 * @param identifier        the stream identifier (odd for client-initiated)
	 * @param initialWindowSize the initial send window advertised by the peer
	 */
	public Http2ClientStream(Http2ClientConnection connection, int identifier, int initialWindowSize) {
		super(connection, identifier, initialWindowSize);
		this.clientConnection = connection;
	}


	/**
	 * <p>
	 * Send a request on this stream. The stream becomes {@code OPEN} and a
	 * {@link SendRequestOperation} is queued on the connection outbound; the
	 * handler is invoked once the complete response is received, or once it is
	 * known that no response will come.
	 * </p>
	 * <p>
	 * Thread-safe. A stream can send at most one request.
	 * </p>
	 *
	 * @param request the request
	 * @param handler the response handler
	 * @throws IllegalStateException if a request has already been sent on this
	 *                               stream
	 */
	public void send(Http2ClientRequest request, Http2ResponseHandler handler) {
		synchronized (this) {
			if(this.handler != null) {
				throw new IllegalStateException("[Http2ClientStream] A request has already been sent on stream " + identifier);
			}
			this.handler = handler;
		}
		if(clientConnection.isClosed()) {
			abort("connection closed");
			return;
		}
		setState(HTTP2_StreamState.OPEN);
		outbound.pushOp(new SendRequestOperation(outbound, this, request));
	}


	/**
	 * <p>
	 * ENDPOINT OPERATED. Decode a header block fragment into the pending
	 * response. Unlike the server-side implementation, no message is fired at
	 * the end of headers: the response is complete on END_STREAM only.
	 * </p>
	 *
	 * @param data           the header block fragment
	 * @param isEndOfHeaders END_HEADERS flag (unused: the HPACK decoder is
	 *                       stateful across fragments)
	 * @return {@code OK}
	 */
	@Override
	public int pushHeaders(HPACK_Data data, boolean isEndOfHeaders) throws IOException {
		if(response == null) { response = new Http2ClientResponse(identifier); }
		Http2ClientResponse target = response;
		connection.inbound.decoder.decode(data, header -> {
			if(connection.HTTP2_isVerbose()) {
				System.out.println("[Http2ClientStream] stream-id=" + identifier + " < " + header);
				LOG.record(DEBUG, Http2ClientStream.class, null, "Http2ClientStream", "stream-id=" + identifier + " < " + header);
			}
			target.addHeader(header);
		});
		return OK;
	}


	/**
	 * <p>
	 * ENDPOINT OPERATED. Append a DATA payload to the pending response and
	 * credit the peer's flow-control windows (connection and stream) with the
	 * payload size.
	 * </p>
	 *
	 * @param fragment the payload
	 * @return {@code OK}, or {@code THROW_ERROR | PROTOCOL_ERROR} if DATA
	 *         arrives before any HEADERS
	 */
	@Override
	public int pushData(LinkedBytes fragment) {
		if(response == null) {
			return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
		}
		response.appendBody(fragment);
		int increment = fragment != null ? fragment.length : 0;
		if(increment > 0) {
			outbound.pushOp(new SendFrame_WINDOW_UPDATE(outbound, CONNECTION_LEVEL_ID, increment));
			outbound.pushOp(new SendFrame_WINDOW_UPDATE(outbound, identifier, increment));
		}
		return OK;
	}


	/**
	 * <p>
	 * ENDPOINT OPERATED. Called by the shared receivers on END_STREAM: the
	 * stream is closed, unregistered from the connection, and the response is
	 * delivered.
	 * </p>
	 */
	@Override
	public synchronized void remoteClose() {
		setState(HTTP2_StreamState.CLOSED);
		clientConnection.removeStream(identifier);
		if(isTerminated.compareAndSet(false, true)) {
			Http2ClientResponse delivered = response != null ? response : new Http2ClientResponse(identifier);
			Http2ResponseHandler h = handler;
			if(h != null) {
				try { h.onResponse(delivered); }
				catch (Exception exception) {
					exception.printStackTrace();
					LOG.record(WARNING, Http2ClientStream.class, null, "Http2ClientStream", "Response handler failed", LOG.format(exception));
				}
				catch (Error error) {
					error.printStackTrace();
					LOG.record(WARNING, Http2ClientStream.class, null, "Http2ClientStream", "Response handler failed", LOG.format(error));
				}
			}
		}
	}


	/**
	 * <p>
	 * Abort the stream: no response will be delivered. Invoked by the connection
	 * when it terminates, or by the stream itself when sending is impossible.
	 * Idempotent.
	 * </p>
	 *
	 * @param cause human-readable cause
	 */
	public void abort(String cause) {
		setState(HTTP2_StreamState.CLOSED);
		clientConnection.removeStream(identifier);
		if(isTerminated.compareAndSet(false, true)) {
			Http2ResponseHandler h;
			synchronized (this) { h = handler; }
			if(h != null) {
				try { h.onAborted(cause); }
				catch (Exception exception) {
					exception.printStackTrace();
					LOG.record(WARNING, Http2ClientStream.class, null, "Http2ClientStream", "Abort handler failed", LOG.format(exception));
				}
				catch (Error error) {
					error.printStackTrace();
					LOG.record(WARNING, Http2ClientStream.class, null, "Http2ClientStream", "Abort handler failed", LOG.format(error));
				}
			}
		}
	}


	/**
	 * @return true once the handler has been notified (response or abortion)
	 */
	public boolean isTerminated() {
		return isTerminated.get();
	}
}
