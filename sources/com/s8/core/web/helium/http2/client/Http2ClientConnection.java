package com.s8.core.web.helium.http2.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.streams.HTTP2_StreamState;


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
 * <li><b>Termination detection</b>: the shared HTTP/2 inbound and outbound
 * ignore {@code onRemotelyClosed} / {@code onReceptionFailed} /
 * {@code onFailed}. The handlers exposed to the transport are wrapped so that
 * these events terminate the connection: pending streams are aborted and the
 * {@link Http2ClientController#onClosed(String)} callback fires exactly
 * once. {@link #close()} (local closing, GOAWAY, protocol error) goes through
 * the same path.</li>
 * <li><b>Outbound accessor</b>: {@link #getOutbound()} returns the HTTP/2
 * outbound (the shared class returns {@code null}).</li>
 * </ul>
 *
 * <h2>Threading</h2>
 * <p>
 * {@link #openStream()}, {@link #send}, {@link #close()} and the accessors are
 * thread-safe. Frame processing is ENDPOINT OPERATED by the transport selector
 * loop.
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

	private final HeInboundHandler inboundHandler;

	private final HeOutboundHandler outboundHandler;


	/**
	 * @param transport     the transport connection (SSL or plain)
	 * @param name          the endpoint name (for logs)
	 * @param configuration the HTTP/2 layer configuration
	 */
	public Http2ClientConnection(HeConnection transport, String name, Http2Configuration configuration) {
		super(transport, name, false /* client side */, configuration);
		this.transport = transport;
		this.inboundHandler = new InboundHandler();
		this.outboundHandler = new OutboundHandler();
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
	 * Get or create the client stream with the given identifier. Called by the
	 * shared frame receivers; streams created here for unknown identifiers (e.g.
	 * server push, unsupported) are harmless placeholders.
	 */
	@Override
	public Http2ClientStream getStream(int identifier) {
		return streams.computeIfAbsent(identifier,
				id -> new Http2ClientStream(this, id, inbound.settings.getInitialWindowSize()));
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
		Http2ClientStream stream = openStream();
		stream.send(request, handler);
		return stream;
	}


	/**
	 * @return the number of streams currently registered (awaiting a response)
	 */
	public int getStreamCount() {
		return streams.size();
	}

	/* </streams> */


	/**
	 * The HTTP/2 outbound (the shared class returns {@code null}).
	 */
	@Override
	public HeOutbound getOutbound() {
		return outbound;
	}


	/**
	 * Handler exposed to the transport: the shared inbound, wrapped to detect
	 * termination.
	 */
	@Override
	public HeInboundHandler getInboundHandler() {
		return inboundHandler;
	}


	/**
	 * Handler exposed to the transport: the shared outbound, wrapped to detect
	 * termination.
	 */
	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outboundHandler;
	}


	/**
	 * @return the transport connection this HTTP/2 connection runs on
	 */
	public HeConnection getTransport() {
		return transport;
	}


	/**
	 * <p>
	 * Thread-safe. Close the connection: the transport is closed, all pending
	 * streams are aborted and the controller is notified. Idempotent. Also
	 * reached from the shared inbound/outbound on protocol errors and GOAWAY.
	 * </p>
	 */
	@Override
	public void close() {
		terminate("closed");
	}


	/**
	 * @return true once the connection has been terminated
	 */
	public boolean isClosed() {
		return isClosed.get();
	}


	/**
	 * Terminate once: close the transport (shared behaviour), abort every
	 * pending stream, notify the controller.
	 *
	 * @param cause human-readable cause
	 */
	private void terminate(String cause) {
		if(isClosed.compareAndSet(false, true)) {
			if(HTTP2_isVerbose()) {
				System.out.println("[Http2ClientConnection] terminated: " + cause);
			}
			try { super.close(); } catch (Throwable t) { t.printStackTrace(); }

			List<Http2ClientStream> pending = new ArrayList<>(streams.values());
			streams.clear();
			for(Http2ClientStream stream : pending) { stream.abort(cause); }

			Http2ClientController controller = clientController;
			if(controller != null) {
				try { controller.onClosed(cause); } catch (Throwable t) { t.printStackTrace(); }
			}
		}
	}


	/**
	 * Inbound handler wrapper: delegates to the shared inbound and turns
	 * transport-level termination events into connection termination.
	 */
	private class InboundHandler implements HeInboundHandler {

		@Override
		public void onReinitializing() { inbound.onReinitializing(); }

		@Override
		public int getRequiredInitialBufferCapacity() { return inbound.getRequiredInitialBufferCapacity(); }

		@Override
		public void onReceived(ByteBuffer buffer) { inbound.onReceived(buffer); }

		@Override
		public void onRemotelyClosed() throws IOException {
			inbound.onRemotelyClosed();
			terminate("remotely closed");
		}

		@Override
		public void onReceptionFailed(IOException exception) throws IOException {
			inbound.onReceptionFailed(exception);
			terminate("reception failed: " + exception.getMessage());
		}
	}


	/**
	 * Outbound handler wrapper: delegates to the shared outbound and turns
	 * transport-level termination events into connection termination.
	 */
	private class OutboundHandler implements HeOutboundHandler {

		@Override
		public int getRequiredInitialBufferCapacity() { return outbound.getRequiredInitialBufferCapacity(); }

		@Override
		public void onSending(ByteBuffer buffer) { outbound.onSending(buffer); }

		@Override
		public void onSent(int nBytesWritten) { outbound.onSent(nBytesWritten); }

		@Override
		public void onRemotelyClosed() {
			outbound.onRemotelyClosed();
			terminate("remotely closed");
		}

		@Override
		public void onFailed(IOException exception) {
			outbound.onFailed(exception);
			terminate("sending failed: " + exception.getMessage());
		}
	}
}
