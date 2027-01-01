package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

import javax.net.ssl.SSLException;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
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
 * Note that is the responsability of the application to flip/clear/compact
 * buffer
 * </p>
 * 
 * @author pc
 *
 */
class StandardRxOutbound implements HeOutbound {

	final StdRxConnection connection;

	public final String name;

	public HeOutboundHandler handler;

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


	public void bind(HeOutboundHandler handler) {
		/* bind to handler */
		this.handler = handler;
		//handler.rxOutbound = this;
	}


	public void initialize() {

		/* bind to connection */
		this.socketChannel = connection.getSocketChannel();

		int initialBufferCapacity = handler.getRequiredInitialBufferCapacity();

		/* allocate buffer */
		networkBuffer = ByteBuffer.allocate(initialBufferCapacity);
	}


	@Override
	public void increaseNetworkBufferCapacity(int sessionProposedCapacity) {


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

	/**
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * @return false if write operation did NOT result into an outbound termination,
	 *         true otherwise
	 */
	public HeEvent write() {


		if (connection.consumeNeed(Need.SEND)) {

			// write as much as possible (I/O operation is always expensive)
			handler.onSending(networkBuffer);

			int nBytesWritten = 0;

			/* buffer READ_MODE start of section */
			// flip to prepare passing on socket channel
			networkBuffer.flip();

			// write operation
			try {
				nBytesWritten = socketChannel.write(networkBuffer);
			} 
			catch (IOException exception) {

				// print exception
				if (isVerbose) {
					System.out.println("[RxOutbound] write encounters an exception:");
					System.out.println("\t" + exception.getMessage());
					System.out.println("\t--> SHUT_DOWN required");
					exception.printStackTrace();
					LOG.record(EXCEPTION, StandardRxOutbound.class, null, "RxOutbound",
						"write encounters an exception:",
						exception.getMessage(),
						"--> SHUT_DOWN required",
						LOG.format(exception));
				}

				// reset flaggetConnection().addNeed(RxConnection.SHUT_DOWN);
				return HeEvent.RX_WRITE_FAILED;
			}

			/*
			 * Everything might not have been written, so compact (and switch to direct
			 * write mode)
			 */
			networkBuffer.compact();
			/* buffer READ_MODE end of section */


			handler.onSent(nBytesWritten);

			/* a peer that stops reading must not hold this connection forever */
			connection.onWritten(nBytesWritten, networkBuffer.position() > 0);

			/* network buffer MUST be cleared to declare that we don't need anymore SEND */
			if (networkBuffer.position() > 0) {
				//
				connection.addNeed(Need.SEND);
			}
			/* remote closing */
			/* (not possible)
			else if (nBytesWritten == -1) {

				return HeEvent.RX_REMOTELY_CLOSED;
			}
			*/
		}
		return HeEvent.NONE;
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
	public ByteBuffer getBuffer() {
		return networkBuffer;
	}



	@Override
	public HeByteBufferInfo getBufferInfo() {
		return new HeByteBufferInfo(networkBuffer);

	}

	@Override
	public int getBufferPosition() {
		return networkBuffer.position();
	}

	@Override
	public String composeBufferInfo() {
		return HeUtilities.printInfo(networkBuffer);

	}


	@Override
	public void flush() {
		if(networkBuffer.position()>0) {


			/*
			 *  stop this process here (trigger sending)
			 * setup callback as this to continue on this mode asynchronously
			 */
			send();
		}
	}


	@Override
	public String getName() {
		return name;
	}

}
