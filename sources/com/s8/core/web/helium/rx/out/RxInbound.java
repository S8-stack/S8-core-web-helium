package com.s8.core.web.helium.rx.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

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
 * Note that is the responsibility of the application to flip/clear/compact
 * buffer
 * </p>
 * 
 * @author pc
 *
 */
public class RxInbound {

	public final RxConnection connection;

	public final String name;

	private final Object bufferLock = new Object();

	/**
	 * the channel
	 */
	SocketChannel socketChannel;

	/**
	 * MUST be left in READ mode.
	 */
	private ByteBuffer networkBuffer;

	/**
	 * Settings
	 */
	public int initialBufferCapacity;
	
	boolean isVerbose;

	private RxInboundController controller;

	public RxInbound(RxConnection connection, String name, int initialBufferCapacity, boolean isVerbose) {
		super();

		this.connection = connection;
		this.name = name + ".inbound";

		this.initialBufferCapacity = initialBufferCapacity;
		this.isVerbose = isVerbose;

	}
	
	
	public void bind(RxInboundController handler) {
		/* link handler */
		this.controller = handler;
		handler.rxInbound = this;
	}
	
	
	public void initialize() {
		
		/** bind to connection */
		this.socketChannel = connection.getSocketChannel();

		synchronized (bufferLock) {
			// set buffer so that first compact left it ready for writing
			networkBuffer = ByteBuffer.allocate(initialBufferCapacity);
			networkBuffer.position(0);
			networkBuffer.limit(0);
		}
		
	}

	/**
	 * 
	 * 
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
			/* allocate new buffer */
			ByteBuffer extendedBuffer = ByteBuffer
					.allocate(sessionProposedCapacity > networkBuffer.capacity() ? sessionProposedCapacity
							: networkBuffer.capacity() * 2);

			/* copy remaining content */
			extendedBuffer.put(networkBuffer);

			/* replace */
			networkBuffer = extendedBuffer;

			/* network buffer is now in READ mode */
			networkBuffer.flip();
		}
	}

	/**
	 * Thread safe
	 * 
	 * @throws IOException
	 */
	public void receive() {
		connection.receive();
	}

	/**
	 * 
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * @return false if inbound has not terminated during read attempt, true
	 *         otherwise
	 * @throws IOException
	 */
	public void read() throws IOException {

		try {
			if (connection.hasNeed(Need.RECEIVE)) {
				
				
				int nBytes = 0;
				synchronized (bufferLock) {
					/* buffer WRITE_MODE start of section */
					// optimize inbound buffer free space
					networkBuffer.compact();

					// read
					nBytes = socketChannel.read(networkBuffer);

					// flip
					networkBuffer.flip();
					/* buffer WRITE_MODE end of section */
				}

				if (nBytes == -1) {
					
					connection.clearNeed(Need.RECEIVE);
					
					controller.onRemotelyClosed();
				}

				// trigger callback function with buffer ready for reading
				else if (nBytes > 0) {

					/* clear need, wait for upper layer ot decide if we need more recieve */
					connection.clearNeed(Need.RECEIVE);

					/* transmit to upper layer */
					controller.onReceived(nBytes);
				}

			}
		} catch (IOException exception) {

			if (isVerbose) {
				System.out.println("[RxInbound] read encounters an exception: " + exception.getMessage());
				System.out.println("\t --> require SHUT_DOWN");
			}

			controller.onReceptionFailed(exception);

			/* exception -> requires shut-down */
			connection.clearNeed(Need.RECEIVE);
			connection.clearNeed(Need.SHUT_DOWN);
		}
	};

	

	/**
	 * 
	 * @param engine
	 * @param applicationBuffer
	 * @return
	 * @throws SSLException
	 */
	public <R, E extends Exception> R accessNetworkBuffer(ByteBufferFunction<R, E> func) throws E {
		synchronized (bufferLock) { return func.apply(networkBuffer); }
	}
	

	/**
	 * 
	 * @param engine
	 * @param applicationBuffer
	 * @return
	 * @throws SSLException
	 */
	/*
	public SSLEngineResult unwrap(SSLEngine engine, ByteBuffer applicationBuffer) throws SSLException {
		synchronized (bufferLock) {
			return engine.unwrap(networkBuffer, applicationBuffer);
		}
	}
	*/

	/**
	 * read bytes from network buffer
	 */
	public byte[] readNetworkBuffer() {
		byte[] bytes = null;
		synchronized (bufferLock) {
			int length = networkBuffer.remaining();
			bytes = new byte[length];
			networkBuffer.get(bytes);
		}
		return bytes;
	}

	public boolean hasRemaingNetworkBytes() {
		synchronized (bufferLock) {
			return networkBuffer.hasRemaining();
		}
	}

	

	
	public HeByteBufferInfo getNetworkBufferInfo() {
		synchronized (bufferLock) {
			return new HeByteBufferInfo(networkBuffer);
		}
	}
	
	public String composeBufferInfo() {
		synchronized (bufferLock) {
			return HeUtilities.printInfo(networkBuffer);
		}
	}

	public byte[] purgeNetworkBytes() {
		synchronized (bufferLock) {
			int nBytes = networkBuffer.limit();
			networkBuffer.position(0);
			byte[] bytes = new byte[nBytes];
			networkBuffer.get(bytes);
			return bytes;
		}
	}
	
	
	
}
