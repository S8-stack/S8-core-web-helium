package com.s8.core.web.helium.ssl.out;

import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

public class Wrap extends Step {

	public Wrap(StdSslOutbound outbound) {
		super(outbound);
	}

	@Override
	public void take() {
		/* <retrieve> */

		/*
		 * Wrapping is greedy, i.e. it retrieves as much application data as possible
		 * before retrying to push to the network
		 */
		out.pump();

		/* </retrieve> */

		try {

			out.printBufferInfo();

			SSLEngineResult result = out.wrap();

	
			if (out.isVerbose && result.bytesConsumed() > 0) {
				System.out.println("[SSL_Outbound] " + out.getName() + " : begin transfer");
			}

			int networkBufferPosition = out.getNetworkBufferPosition();
			int applicationBufferPosition = out.getApplicationBufferPosition();

			/*
			 * <handshake-status> handshake status is higher order than wrapResult
			 */

			switch (result.getHandshakeStatus()) {

			/*
			 * From javadoc -> The SSLEngine needs to receive data from the remote side
			 * before handshaking can continue.
			 */
			case NEED_WRAP:
				switch (result.getStatus()) {

				case OK:
					out.thenWrap();
					break; /* continue */

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					out.thenWrap();
					break; /* continue */

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow(); // will trigger send if
																						// necessary
					if (isSendingRequired) {
						out.thenSend();
					} else {
						out.thenWrap();
					}
					break; /* continue */

				case CLOSED:
					out.thenClose();
					break;

				default:
					throw new SSLException("Unsupported result status : " + result.getStatus());
				}
				break;

			case NEED_UNWRAP:
			case NEED_UNWRAP_AGAIN:

				switch (result.getStatus()) {

				/* before switching to unwrap, release what has been written */
				case OK:

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend();
					}
					out.thenUnwrap(); /* in any case, stop here */
					break;

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend();
					}
					out.thenUnwrap(); /* in any case, stop here */
					break;

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (isSendingRequired || networkBufferPosition > 0) {
						out.thenSend();
					}
					out.thenUnwrap(); /* in any case, stop here */
					break;
				/* in any case, stop here */

				case CLOSED:
					out.thenUnwrap();
					out.thenClose();
					break; /* stop */

				default:
					throw new SSLException("Unsupported result status : " + result.getStatus());
				}
				break;

				/*
				 * (From java doc): The SSLEngine needs the results of one (or more) delegated
				 * tasks before handshaking can continue.
				 */
			case NEED_TASK:

				switch (result.getStatus()) {

				case OK:
					out.thenRunDelegated();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend();
					} else {
						out.thenWrap();
						/* continue */ }
					break;

				case BUFFER_UNDERFLOW:
					out.thenRunDelegated();
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend();
					} else {
						out.thenWrap();
						/* continue */ }
					break;

				case BUFFER_OVERFLOW:
					out.thenRunDelegated();
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0 || isSendingRequired) {
						out.thenSend();
					} else {
						out.thenWrap();
						/* continue */ }
					break;

				case CLOSED:
					out.thenRunDelegated();
					out.thenClose();
					break; /* stop */

				default:
					throw new SSLException("Unsupported result status : " + result.getStatus());
				}
				break;

				/*
				 * From java doc: The SSLEngine has just finished handshaking.
				 */
			case FINISHED:

				switch (result.getStatus()) {

				case OK:

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend();
					}

					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						out.thenWrap();
					}

					/* in any case wake-up inbound side to notify FINISHED */
					out.thenUnwrap();
					break;

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend();
					}
					if (applicationBufferPosition > 0) {
						out.thenWrap();
					}
					/* in any case wake-up inbound side to notify FINISHED */
					out.thenUnwrap();
					break;

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0 | isSendingRequired) {
						out.thenSend();
					}
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					if (applicationBufferPosition > 0) {
						out.thenWrap();
					}
					/* in any case wake-up inbound side to notify FINISHED */
					out.thenUnwrap();
					break;

				case CLOSED:
					out.thenClose();
					break;

				default:
					throw new SSLException("Unsupported result status : " + result.getStatus());
				}
				break;

			case NOT_HANDSHAKING:
				switch (result.getStatus()) {

				case OK:
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend(); /* STOP_AND_SEND */
					}
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						out.thenWrap();
					}
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						out.thenReceive();
					}
					break;

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.thenSend(); /* STOP_AND_SEND */
					} /* STOP_AND_SEND */
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						out.thenWrap();
					} /* STOP_AND_SEND */
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						out.thenReceive();
					}
					break;

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (isSendingRequired || networkBufferPosition > 0) {
						out.thenSend(); /* STOP_AND_SEND */
					} /* STOP_AND_SEND */
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						out.thenWrap();
					} /* STOP_AND_SEND */
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						out.thenReceive();
					}
					break;

				case CLOSED:
					out.thenClose();
					break;

				default:
					throw new SSLException("Unsupported result status : " + result.getStatus());
				}
				break;

			default:
				throw new SSLException("Unsupported case : " + result.getHandshakeStatus());
			}

		} catch (SSLException exception) {
			if (out.isVerbose) {
				System.out.println("[Wrapping]: SSL_Exception causes endpoint to close.");
				exception.printStackTrace();
			}
			// Everything went wrong, so try launching the closing procedure
			out.thenClose();
		}
	}

}
