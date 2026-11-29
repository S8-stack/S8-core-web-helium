package com.s8.core.web.helium.http2.client;

import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;


/**
 * <h1>Http2ClientController</h1>
 * <p>
 * Application-side controller of a client HTTP/2 connection
 * ({@link Http2ClientConnection}). It extends the shared
 * {@link StdHttp2ConnectionController} so that the shared connection class can
 * bind it, and adds the connection-level events a client cares about. HTTP/2
 * is the top of the stack: the controller is the only thing driving the
 * connection, nothing wraps it as an {@code HeConnection}.
 * </p>
 * <p>
 * On the client side, messages are not dispatched at connection level: each
 * request carries its own {@link Http2ResponseHandler}, invoked when the
 * response of <i>that</i> stream is complete. {@link #onMessageReceived} is
 * therefore a no-op by default (it would only be called for unsolicited
 * server-initiated messages, which this client does not support).
 * </p>
 *
 * <h2>Threading</h2>
 * <p>
 * All callbacks are ENDPOINT OPERATED: invoked on the selector loop thread of
 * the transport client hosting the connection. Callbacks must not block.
 * </p>
 *
 * @author pc
 */
public abstract class Http2ClientController extends StdHttp2ConnectionController {


	/**
	 * Called once the controller is bound to its connection ({@link #connection}
	 * is set). Default: nothing.
	 */
	@Override
	public void onBound() {
		/* default: nothing */
	}


	/**
	 * Called when the connection stack is initialized (before the preface is
	 * sent). Default: nothing.
	 */
	@Override
	public void initialize() {
		/* default: nothing */
	}


	/**
	 * Not used on the client side (responses are delivered per stream through
	 * {@link Http2ResponseHandler}). Default: nothing.
	 */
	@Override
	public void onMessageReceived(Http2Request request) {
		/* default: nothing */
	}


	/**
	 * <p>
	 * Called exactly once when the connection is terminated, whatever the cause:
	 * remote closure, I/O failure, GOAWAY, protocol error or local
	 * {@code close()}. All streams still open at that time have already been
	 * aborted (their handlers' {@code onAborted} invoked).
	 * </p>
	 *
	 * @param cause human-readable cause of the termination
	 */
	public abstract void onClosed(String cause);


	/**
	 * <p>
	 * Raw transport interruption event (see {@link HeEvent}), forwarded by the
	 * connection right before it terminates itself. Default: nothing, since
	 * {@link #onClosed(String)} fires immediately after with the event as
	 * cause. Override only to inspect the raw event.
	 * </p>
	 *
	 * @param event the interruption event reported by the transport
	 */
	@Override
	public void onInterrupted(HeEvent event) {
		/* default: nothing, onClosed follows */
	}


	/**
	 * @return the connection, typed as a client connection
	 */
	public Http2ClientConnection getClientConnection() {
		return (Http2ClientConnection) connection;
	}
}
