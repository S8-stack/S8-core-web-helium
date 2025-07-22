package com.s8.core.web.helium.rx.in;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.rx.Need;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.utilities.ByteBufferFunction;
import com.s8.core.web.helium.utilities.HeUtilities;

/**
 * <h1>IOReactive</h1>
 * <p>
 * Based on the "don't call us, we'll call you" principle. Namely, use this
 * class by overriding this method and supply bytes when required.
 * </p>
 * <p>
 * Note that is the responsability of the application to flip/clear/compact
 * buffer
 * </p>
 * 
 * @author pc
 *
 */
public class RxOutbound {

	final RxConnection connection;

	private final Object bufferLock = new Object();

	public final String name;

	public RxOutboundController controller;

	/**
	 * socket channel
	 */
	private SocketChannel socketChannel;

	/**
	 * the outbound byte buffer. MUST be left in WRITE mode.
	 */
	private ByteBuffer networkBuffer;

	
	public int initialBufferCapacity;
	final boolean isVerbose;

	public RxOutbound(RxConnection connection, String name, int initialBufferCapacity,
			boolean isVerbose) {
		super();

		this.connection = connection;
		this.name = name + ".outbound";

		this.initialBufferCapacity = initialBufferCapacity;
		this.isVerbose = isVerbose;
	}
	
	
	public void bind(RxOutboundController handler) {
		/* bind to handler */
		this.controller = handler;
		handler.rxOutbound = this;

		handler.onBound();
	}
	
	
	public void initialize() {
		
		/* bind to connection */
		this.socketChannel = connection.getSocketChannel();
		

		/* allocate buffer */
		synchronized (bufferLock) {
			networkBuffer = ByteBuffer.allocate(initialBufferCapacity);
		}
		
	}
	

	/**
	 * Compares <code>sessionProposedCapacity<code> with buffer's capacity. If
	 * buffer's capacity is smaller, returns a buffer with the proposed capacity. If
	 * it's equal or larger, returns a buffer with capacity twice the size of the
	 * initial one.
	 *
	 * @param buffer                  - the buffer to be enlarged.
	 * @param sessionProposedCapacity - the minimum size of the new buffer, proposed
	 *                                by {@link SSLSession}.
	 * @return A new buffer with a larger capacity.
	 */
	public void increaseNetworkBufferCapacity(int sessionProposedCapacity) {

		synchronized (bufferLock) {
			if (sessionProposedCapacity > networkBuffer.capacity()) {

				/* allocate new buffer */
				ByteBuffer extendedBuffer = ByteBuffer.allocate(sessionProposedCapacity);

				/* put networkBuffer in READ mode */
				networkBuffer.flip();

				/* copy remaining content */
				extendedBuffer.put(networkBuffer);

				/* replace (networkBuffer is in WRITE mode) */
				networkBuffer = extendedBuffer;
			}
		}
	}

	/**
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * @return false if write operation did NOT result into an outbound termination,
	 *         true otherwise
	 */
	public void write() {

		try {
			if (connection.hasNeed(Need.SEND)) {

				// write as much as possible (I/O operation is always expensive)
				controller.onPreSending();

				int nBytesWritten = 0;

				synchronized (bufferLock) {
					/* buffer READ_MODE start of section */
					// flip to prepare passing on socket channel
					networkBuffer.flip();

					// write operation
					nBytesWritten = socketChannel.write(networkBuffer);

					/*
					 * Everything might not have been written, so compact (and switch to direct
					 * write mode)
					 */
					networkBuffer.compact();
					/* buffer READ_MODE end of section */
				}

				controller.onPostSending(nBytesWritten);

				/* network buffer MUST be cleared to declare that we don't need anymore SEND */
				if (networkBuffer.position() == 0) {
					//
					connection.clearNeed(Need.SEND);
				}
				/* remote closing */
				else if (nBytesWritten == -1) {

					// reset flag
					connection.addNeed(Need.SHUT_DOWN);

					controller.onRemotelyClosed();
				}
			}
		} catch (IOException exception) {

			// print exception
			if (isVerbose) {
				System.out.println("[RxOutbound] write encounters an exception:");
				System.out.println("\t" + exception.getMessage());
				System.out.println("\t--> SHUT_DOWN required");
				exception.printStackTrace();
			}

			// reset flaggetConnection().addNeed(RxConnection.SHUT_DOWN);

			controller.onFailed(exception);
		}

	}

	/**
	 * Thread safe
	 */
	public void send() {
		connection.send();
	}

	
	public SSLEngineResult wrap(SSLEngine engine, ByteBuffer applicationBuffer) throws SSLException {
		synchronized (bufferLock) { return engine.wrap(applicationBuffer, networkBuffer); }
	}
	
	public <R> R forNetworkBuffer(ByteBufferFunction<R> func) throws Exception {
		synchronized (bufferLock) { return func.apply(networkBuffer); }
	}

	public void writeNetworkBuffer(byte[] bytes) {
		synchronized (bufferLock) {
			int n = Math.min(networkBuffer.remaining(), bytes.length);
			networkBuffer.put(bytes, 0, n);
		}
	}

	public HeByteBufferInfo getNetworkBufferInfo() {
		synchronized (bufferLock) {
			return new HeByteBufferInfo(networkBuffer);
		}
	}
	
	public int getNetworkBufferPosition() {
		synchronized (bufferLock) { return networkBuffer.position(); }
	}

	public String composeBufferInfo() {
		synchronized (bufferLock) {
			return HeUtilities.printInfo(networkBuffer);
		}
	}
	

	public void flush() {
		// if there is actually new bytes, send them
		if(networkBuffer.position()>0) {


			/*
			 *  stop this process here (trigger sending)
			 * setup callback as this to continue on this mode asynchronously
			 */
			send();
		}
	}

}
