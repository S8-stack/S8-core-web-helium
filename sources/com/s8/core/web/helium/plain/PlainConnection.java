package com.s8.core.web.helium.plain;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;


/**
 * <h1>PlainConnection</h1>
 * <p>
 * Pass-through (un-encrypted) adapter sitting between a transport (Rx)
 * connection and an application-protocol layer (HTTP/2) that was designed to
 * run on top of the SSL layer. It occupies, in the stack, the place of the
 * {@code StdSslConnection}: it is a {@link HeConnection} for the layer above
 * and a {@link HeConnectionHandler} (plus inbound/outbound handlers) for the
 * layer below.
 * </p>
 *
 * <h2>Why this layer is needed</h2>
 * <p>
 * The shared HTTP/2 classes rely on a few services that the SSL layer
 * provides implicitly and that the raw Rx layer does not:
 * </p>
 * <ul>
 * <li><b>Receive re-arming</b>: the Rx inbound clears its RECEIVE need after
 * each {@code onReceived} and expects the upper layer to call
 * {@code receive()} again. The SSL inbound does it; the HTTP/2 inbound does
 * not (it stops on {@code STOP_AND_GET_MORE_NETWORK_BYTES} without re-arming).
 * This adapter re-arms reception after every delivery while the connection is
 * open.</li>
 * <li><b>Buffer capacity</b>: the HTTP/2 inbound/outbound answer {@code -1}
 * ("no clue") to {@code getRequiredInitialBufferCapacity()}, which the Rx
 * layer would pass to {@code ByteBuffer.allocate}. The adapter substitutes a
 * default capacity large enough for one maximum-size HTTP/2 frame.</li>
 * <li><b>Send continuity</b>: the Rx outbound clears its SEND need when the
 * network buffer is empty after a write. If the HTTP/2 outbound stopped on
 * {@code STOP_AND_GET_MORE_BUFFER_SPACE} and asked to resume <i>during</i>
 * {@code onSending}, the resume request is consumed by the current write and
 * the remaining operations stall. The adapter tracks send requests with the
 * {@link #sendRequested} flag and re-pumps the upper layer in {@code onSent}
 * (so the buffer is non-empty and the need is kept). Requests made by
 * <i>other threads</i> right after {@code onSent} can still be lost by the
 * Rx layer; {@link #isSendPending()} lets the hosting client loop re-assert
 * them at the next iteration (see {@code StdRxClient.addSelectLoopHook}).</li>
 * <li><b>Termination</b>: the Rx layer reports remote closure and failures but
 * does not close the connection. The adapter forwards the event to the upper
 * layer (once) and requests the closing of the transport connection so the
 * hosting loop can finalize it.</li>
 * </ul>
 *
 * <h2>Threading</h2>
 * <p>
 * All {@code on*} callbacks are ENDPOINT OPERATED (called by the transport
 * selector loop). {@link #send()}, {@link #receive()} and {@link #close()} are
 * thread-safe.
 * </p>
 *
 * @author pc
 */
public class PlainConnection implements HeConnection, HeConnectionHandler, HeInboundHandler, HeOutboundHandler {


	/**
	 * Default network buffer capacity when the upper layer gives no hint: one
	 * maximum-size HTTP/2 frame (16384 payload + 9 header) with margin.
	 */
	public final static int DEFAULT_BUFFER_CAPACITY = HeOutbound.DEFAULT_INITIAL_BUFFER_CAPACITY;


	/**
	 * the transport connection
	 */
	private final HeConnection transport;

	/**
	 * the handler of the upper layer (bound via {@link #bind})
	 */
	private HeConnectionHandler upper;

	private HeInboundHandler upperInbound;

	private HeOutboundHandler upperOutbound;

	/**
	 * set by {@link #send()}, cleared when the upper layer has been pumped
	 */
	private final AtomicBoolean sendRequested = new AtomicBoolean(false);

	/**
	 * set once the connection is closed (locally or remotely)
	 */
	private final AtomicBoolean isClosed = new AtomicBoolean(false);

	private final boolean isVerbose;


	/**
	 * @param transport the transport connection this adapter sits on
	 * @param isVerbose verbosity of this layer
	 */
	public PlainConnection(HeConnection transport, boolean isVerbose) {
		super();
		this.transport = transport;
		this.isVerbose = isVerbose;
	}


	/**
	 * Bind the handler of the upper layer. Must be called before the transport
	 * connection is initialized. Fires {@code upper.onBound()}.
	 *
	 * @param upper the connection handler of the layer above
	 */
	public void bind(HeConnectionHandler upper) {
		this.upper = upper;
		this.upperInbound = upper.getInboundHandler();
		this.upperOutbound = upper.getOutboundHandler();
		upper.onBound();
	}


	/* <HeConnection: services offered to the upper layer> */

	/**
	 * Thread-safe. Request reception on the transport.
	 */
	@Override
	public void receive() {
		if(!isClosed.get()) { transport.receive(); }
	}


	/**
	 * Thread-safe. Flag a pending send request and request sending on the
	 * transport.
	 */
	@Override
	public void send() {
		if(!isClosed.get()) {
			sendRequested.set(true);
			transport.send();
		}
	}


	/**
	 * The inbound is the transport's one: bytes are not transformed by this
	 * layer.
	 */
	@Override
	public HeInbound getInbound() {
		return transport.getInbound();
	}


	/**
	 * The outbound is the transport's one: bytes are not transformed by this
	 * layer.
	 */
	@Override
	public HeOutbound getOutbound() {
		return transport.getOutbound();
	}


	/**
	 * Thread-safe. Request the closing of the transport connection (finalized by
	 * the hosting loop). Idempotent.
	 */
	@Override
	public void close() {
		if(isClosed.compareAndSet(false, true)) {
			if(isVerbose) { System.out.println("[PlainConnection] closing"); }
			transport.close();
		}
	}


	/**
	 * @return the transport connection this adapter sits on
	 */
	public HeConnection getTransport() {
		return transport;
	}


	/**
	 * @return true once the connection has been closed locally or remotely
	 */
	public boolean isClosed() {
		return isClosed.get();
	}


	/**
	 * @return true if a send has been requested by the upper layer and has not
	 *         been served by an {@code onSending} yet (used by the hosting loop
	 *         to re-assert the SEND need of the transport)
	 */
	public boolean isSendPending() {
		return sendRequested.get() && !isClosed.get();
	}

	/* </HeConnection> */



	/* <HeConnectionHandler: services offered to the transport> */

	/**
	 * Cascade initialization to the upper layer (called by the transport
	 * connection's {@code initialize()}).
	 */
	@Override
	public void initialize() {
		upper.initialize();
	}


	@Override
	public HeInboundHandler getInboundHandler() {
		return this;
	}


	@Override
	public HeOutboundHandler getOutboundHandler() {
		return this;
	}


	@Override
	public void onBound() {
		/* nothing to do */
	}

	/* </HeConnectionHandler> */



	/* <HeInboundHandler> */

	@Override
	public void onReinitializing() {
		upperInbound.onReinitializing();
	}


	/**
	 * Substitute a usable default when the upper layer has no requirement.
	 */
	@Override
	public int getRequiredInitialBufferCapacity() {
		int capacity = upperInbound.getRequiredInitialBufferCapacity();
		return capacity > 0 ? capacity : DEFAULT_BUFFER_CAPACITY;
	}


	/**
	 * Deliver the bytes to the upper layer, then re-arm reception.
	 */
	@Override
	public void onReceived(ByteBuffer buffer) {
		upperInbound.onReceived(buffer);
		if(!isClosed.get()) { transport.receive(); }
	}


	/**
	 * Forward the remote closure to the upper layer (both inbound and outbound
	 * handlers, as the SSL layer does) and close the transport. This single
	 * method serves both {@link HeInboundHandler} and {@link HeOutboundHandler}
	 * (same signature in both interfaces).
	 */
	@Override
	public void onRemotelyClosed() {
		if(isVerbose) { System.out.println("[PlainConnection] remotely closed"); }
		try {
			try { upperInbound.onRemotelyClosed(); } catch (IOException e) { if(isVerbose) { e.printStackTrace(); } }
			upperOutbound.onRemotelyClosed();
		}
		finally { close(); }
	}


	/**
	 * Forward the failure to the upper layer and close the transport.
	 */
	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		if(isVerbose) { System.out.println("[PlainConnection] reception failed: " + exception.getMessage()); }
		try { upperInbound.onReceptionFailed(exception); }
		finally { close(); }
	}

	/* </HeInboundHandler> */



	/* <HeOutboundHandler> */

	/**
	 * Clear the pending-send flag (the request is being served) and let the
	 * upper layer fill the buffer.
	 */
	@Override
	public void onSending(ByteBuffer buffer) {
		sendRequested.set(false);
		upperOutbound.onSending(buffer);
	}


	/**
	 * Notify the upper layer, then, if a send was requested while the buffer was
	 * being filled or written, pump the upper layer again right away so the
	 * transport sees a non-empty buffer and keeps its SEND need.
	 */
	@Override
	public void onSent(int nBytesWritten) {
		upperOutbound.onSent(nBytesWritten);
		if(!isClosed.get() && sendRequested.getAndSet(false)) {
			upperOutbound.onSending(transport.getOutbound().getBuffer());
		}
	}




	/**
	 * Forward the write failure to the upper layer and close the transport.
	 */
	@Override
	public void onFailed(IOException exception) {
		if(isVerbose) { System.out.println("[PlainConnection] sending failed: " + exception.getMessage()); }
		try { upperOutbound.onFailed(exception); }
		finally { close(); }
	}

	/* </HeOutboundHandler> */
}
