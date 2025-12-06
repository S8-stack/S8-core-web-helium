package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

import javax.net.ssl.SSLException;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.rx.RxOutboundController;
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
public class StandardRxOutbound implements RxOutbound {

	final StdRxConnection connection;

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


	final boolean isVerbose;

	public StandardRxOutbound(StdRxConnection connection, String name, boolean isVerbose) {
		super();

		this.connection = connection;
		this.name = name + ".outbound";

		this.isVerbose = isVerbose;
	}


	public void bind(RxOutboundController handler) {
		/* bind to handler */
		this.controller = handler;
		//handler.rxOutbound = this;
	}


	public void initialize() {

		/* bind to connection */
		this.socketChannel = connection.getSocketChannel();

		int initialBufferCapacity = controller.getInitialBufferCapacity();

		/* allocate buffer */
		synchronized (bufferLock) {
			networkBuffer = ByteBuffer.allocate(initialBufferCapacity);
		}

	}


	@Override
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
	@Override
	public void send() {
		connection.send();
	}

	/**
	 * 
	 * @param engine
	 * @param applicationBuffer
	 * @return
	 * @throws SSLException
	 */
	@Override
	public <R, E extends Exception> R accessNetworkBuffer(ByteBufferFunction<R, E> func) throws E {
		synchronized (bufferLock) { return func.apply(networkBuffer); }
	}


	@Override
	public void writeNetworkBuffer(byte[] bytes) {
		synchronized (bufferLock) {
			int n = Math.min(networkBuffer.remaining(), bytes.length);
			networkBuffer.put(bytes, 0, n);
		}
	}

	@Override
	public HeByteBufferInfo getNetworkBufferInfo() {
		synchronized (bufferLock) {
			return new HeByteBufferInfo(networkBuffer);
		}
	}

	@Override
	public int getNetworkBufferPosition() {
		synchronized (bufferLock) { return networkBuffer.position(); }
	}

	@Override
	public String composeBufferInfo() {
		synchronized (bufferLock) {
			return HeUtilities.printInfo(networkBuffer);
		}
	}


	@Override
	public void flush() {
		synchronized (bufferLock) {
			if(networkBuffer.position()>0) {


				/*
				 *  stop this process here (trigger sending)
				 * setup callback as this to continue on this mode asynchronously
				 */
				send();
			}
		}		
	}


	@Override
	public String getName() {
		return name;
	}

}
