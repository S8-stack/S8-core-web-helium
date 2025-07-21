package com.s8.core.web.helium.ssl.out;

import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

public class Wrap extends Step {

	public Wrap(SslOutbound outbound) {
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

	
			if (result.bytesConsumed() > 0) {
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
					thenWrap();
					break; /* continue */

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					thenWrap();
					break; /* continue */

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow(); // will trigger send if
																						// necessary
					if (isSendingRequired) {
						thenSend();
					} else {
						thenWrap();
					}
					break; /* continue */

				case CLOSED:
					thenClose();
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
						thenSend();
					}
					thenUnwrap(); /* in any case, stop here */
					break;

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						thenSend();
					}
					thenUnwrap(); /* in any case, stop here */
					break;

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (isSendingRequired || networkBufferPosition > 0) {
						thenSend();
					}
					thenUnwrap(); /* in any case, stop here */
					break;
				/* in any case, stop here */

				case CLOSED:
					thenUnwrap();
					thenClose();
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
					thenRunDelegated();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						thenSend();
					} else {
						thenWrap();
						/* continue */ }
					break;

				case BUFFER_UNDERFLOW:
					thenRunDelegated();
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						thenSend();
					} else {
						thenWrap();
						/* continue */ }
					break;

				case BUFFER_OVERFLOW:
					thenRunDelegated();
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0 || isSendingRequired) {
						thenSend();
					} else {
						thenWrap();
						/* continue */ }
					break;

				case CLOSED:
					thenRunDelegated();
					thenClose();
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
						thenSend();
					}

					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						thenWrap();
					}

					/* in any case wake-up inbound side to notify FINISHED */
					thenUnwrap();
					break;

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						thenSend();
					}
					if (applicationBufferPosition > 0) {
						thenWrap();
					}
					/* in any case wake-up inbound side to notify FINISHED */
					thenUnwrap();
					break;

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0 | isSendingRequired) {
						thenSend();
					}
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					if (applicationBufferPosition > 0) {
						thenWrap();
					}
					/* in any case wake-up inbound side to notify FINISHED */
					thenUnwrap();
					break;

				case CLOSED:
					thenClose();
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
						thenSend(); /* STOP_AND_SEND */
					}
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						thenWrap();
					}
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						thenReceive();
					}
					break;

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						thenSend(); /* STOP_AND_SEND */
					} /* STOP_AND_SEND */
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						thenWrap();
					} /* STOP_AND_SEND */
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						thenReceive();
					}
					break;

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (isSendingRequired || networkBufferPosition > 0) {
						thenSend(); /* STOP_AND_SEND */
					} /* STOP_AND_SEND */
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						thenWrap();
					} /* STOP_AND_SEND */
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						thenReceive();
					}
					break;

				case CLOSED:
					thenClose();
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
			thenClose();
		}
	}

}
