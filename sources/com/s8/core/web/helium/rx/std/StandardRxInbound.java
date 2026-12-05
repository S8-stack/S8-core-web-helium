package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.utilities.HeUtilities;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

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
class StandardRxInbound implements HeInbound {

	public final StdRxConnection connection;

	public final String name;

	//private final Object bufferLock = new Object();

	/**
	 * the channel
	 */
	SocketChannel socketChannel;

	/**
	 * MUST be left in READ mode.
	 */
	private ByteBuffer buffer;


	boolean isVerbose;

	private HeInboundHandler handler;

	public StandardRxInbound(StdRxConnection connection, String name, boolean isVerbose) {
		super();

		this.connection = connection;
		this.name = name + ".inbound";

		this.isVerbose = isVerbose;

	}


	public void bind(HeInboundHandler handler) {
		/* link handler */
		this.handler = handler;
		//handler.rxInbound = this;
	}


	public void initialize() {

		/** bind to connection */
		this.socketChannel = connection.getSocketChannel();

		int initialBufferCapacity = handler.getRequiredInitialBufferCapacity();


		// set buffer so that first compact left it ready for writing
		buffer = ByteBuffer.allocate(initialBufferCapacity);
		buffer.position(0);
		buffer.limit(0);

	}


	@Override
	public void increaseBufferCapacity(int sessionProposedCapacity) {

		/* allocate new buffer */
		ByteBuffer extendedBuffer = ByteBuffer
				.allocate(sessionProposedCapacity > buffer.capacity() ? sessionProposedCapacity
						: buffer.capacity() * 2);

		/* copy remaining content */
		extendedBuffer.put(buffer);

		/* replace */
		buffer = extendedBuffer;

		/* network buffer is now in READ mode */
		buffer.flip();

	}

	/**
	 * Thread safe
	 * 
	 * @throws IOException
	 */
	@Override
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
	public HeEvent read() {
		
		/* clear need, wait for upper layer ot decide if we need more receive */
		if (connection.consumeNeed(Need.RECEIVE)) {

			int nBytes = 0;
			/* buffer WRITE_MODE start of section */
			// optimize inbound buffer free space
			buffer.compact();

			// read
			try {
				nBytes = socketChannel.read(buffer);
			} 
			catch (IOException exception) {

				if (isVerbose) {
					System.out.println("[RxInbound] read encounters an exception: " + exception.getMessage());
					System.out.println("\t --> require SHUT_DOWN");
					LOG.record(EXCEPTION, StandardRxInbound.class, null, "RxInbound", "read encounters an exception: " + exception.getMessage(), "--> require SHUT_DOWN");
				}
				return HeEvent.RX_READ_FAILED;
			}

			// flip
			buffer.flip();
			/* buffer WRITE_MODE end of section */


			if (nBytes == -1) {
				return HeEvent.RX_REMOTELY_CLOSED;
				//connection.onRxRemotelyClosed();
			}

			// trigger callback function with buffer ready for reading
			else if (nBytes > 0) {

				/* transmit to upper layer */
				handler.onReceived(buffer);
			}
		}
		
		return HeEvent.NONE;
	};



	@Override
	public ByteBuffer getBuffer() {
		return buffer;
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


	@Override
	public boolean hasRemaingNetworkBytes() {
		return buffer.hasRemaining();
	}



	@Override
	public HeByteBufferInfo getBufferInfo() {
		return new HeByteBufferInfo(buffer);
	}

	@Override
	public String composeBufferInfo() {
		return HeUtilities.printInfo(buffer);
	}


	@Override
	public byte[] purgeBytes() {
		int nBytes = buffer.limit();
		buffer.position(0);
		byte[] bytes = new byte[nBytes];
		buffer.get(bytes);
		return bytes;
	}


	@Override
	public String getName() {
		return name;
	}

}
