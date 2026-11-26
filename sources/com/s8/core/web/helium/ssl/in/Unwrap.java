package com.s8.core.web.helium.ssl.in;

import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

class Unwrap extends Step {


	public Unwrap(StdSslInbound inbound) {
		super(inbound);
	}

	@Override
	public void take() {

		try {
 
			SSLEngineResult result = in.unwrap();

			switch (result.getHandshakeStatus()) {

			/*
			 * From javadoc -> The SSLEngine needs to receive data from the remote side
			 * before handshaking can continue.
			 */
			case NEED_UNWRAP:
			case NEED_UNWRAP_AGAIN:

				switch (result.getStatus()) {

				/* everything is fine, so process normally -> one more run */
				case OK: in.thenUnwrap(); break;

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivedRequired = in.handleNetworkBufferUnderflow();
					if (isReceivedRequired) { in.thenReceive(); }
					else { in.thenUnwrap(); }
					break;

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					in.thenUnwrap(); 
					break;

				/* this side has been closed, so initiate closing */
				case CLOSED: in.thenClose(); break;

				default:
					throw new SSLException("Unsupported SSLResult status");
				}
				break;

			case NEED_WRAP:

				switch (result.getStatus()) {

				/* not need to continue */
				/* launch outbound side, do not add a loop */
				case OK: in.thenWrap(); break; /* stop */

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivedRequired = in.handleNetworkBufferUnderflow();
					if (isReceivedRequired) { in.thenWrap(); in.thenReceive(); } 
					else { in.thenWrap();}
					break;

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					in.thenWrap(); 
					break; /* stop */

				/* this side has been closed, so initiate closing */
				case CLOSED: in.thenClose(); break; /* stop */

				default:
					throw new SSLException("Unsupported SSLResult status");
				}
				break;

				/*
				 * (From java doc): The SSLEngine needs the results of one (or more) delegated
				 * tasks before handshaking can continue.
				 */
			case NEED_TASK:
				switch (result.getStatus()) {

				/* handle delegated task */
				case OK: in.thenRunDelegated(); in.thenUnwrap(); break;

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					in.thenRunDelegated();
					boolean isReceivedRequired = in.handleNetworkBufferUnderflow();
					if (isReceivedRequired) {
						in.thenReceive();
					} else {
						in.thenUnwrap();
					}
					break;

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.thenRunDelegated();
					in.handleApplicationBufferOverflow();
					in.thenUnwrap();
					break;

				/* this side has been closed, so initiate closing */
				case CLOSED: in.thenClose(); break; /* stop */

				default:
					throw new SSLException("Unsupported SSLResult status");
				}
				break;

				/*
				 * From java doc: The SSLEngine has just finished handshaking.
				 */
			case FINISHED:

				switch (result.getStatus()) {

				case OK:
					if(in.handledInbound.hasRemaingNetworkBytes()) {
						in.thenUnwrap(); in.thenWrap();
					}
					else {
						/* continue is something is left to read from network */
						in.thenReceive(); in.thenWrap();
					}
					break;
					

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivingRequired = in.handleNetworkBufferUnderflow();
					if (isReceivingRequired) {
						in.thenReceive(); /* stop to wait for endword data */
					} 
					else if(in.handledInbound.hasRemaingNetworkBytes()){ in.thenUnwrap(); in.thenWrap(); }
					else { in.thenReceive(); in.thenWrap(); }/* continue is something is left to read from network */
					break;

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					if(in.handledInbound.hasRemaingNetworkBytes()) { in.thenUnwrap(); in.thenWrap(); }
					else { in.thenReceive(); in.thenWrap(); }/* continue is something is left to read from network */
					break;

				/* this side has been closed, so initiate closing */
				case CLOSED: in.thenClose(); break;  /* terminated */

				default:
					throw new SSLException("Unsupported SSLResult status");
				}
				break;

			case NOT_HANDSHAKING:

				switch (result.getStatus()) {

				case OK:
					if(in.handledInbound.hasRemaingNetworkBytes()) { in.thenUnwrap(); }
					else { in.thenReceive(); } /* continue is something is left to read from network */
					break;
					
				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivingRequired = in.handleNetworkBufferUnderflow();
					if (isReceivingRequired) { in.thenReceive(); } /* stop to wait for entword data */
					else if(in.handledInbound.hasRemaingNetworkBytes()) { in.thenUnwrap(); }
					else { in.thenReceive(); }
					break;

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					if(in.handledInbound.hasRemaingNetworkBytes()) { in.thenUnwrap(); }
					else { in.thenReceive(); }
					break;
					
				/* this side has been closed, so initiate closing */
				case CLOSED: in.thenClose(); break;
				
				default:
					throw new SSLException("Unsupported SSLResult status");
				}
				break;

			default:
				throw new SSLException("Unsupported case : " + result.getHandshakeStatus());

			}

		} catch (SSLException exception) {

			

			if (in.isVerbose) {
				exception.printStackTrace();
				
				// analyze exception as much as possible

				byte[] bytes = in.handledInbound.purgeNetworkBytes();

				System.out.println("Try casting to plain text: " + new String(bytes));
			}

			/* re-initialize engine */
			// getConnection().initializeSSLEngine();

			// ssl_onReinitializing();

			/*
			 * this side has been closed , so initiate closing
			 * 
			 * Renegotiation Disabled in Java 8+ Starting from Java 8 (JDK 8u291), TLS
			 * renegotiation is disabled by default due to security vulnerabilities like
			 * CVE-2009-3555 (Man-in-the-Middle attack on renegotiation). If a server or
			 * client tries to renegotiate, Java may terminate the connection.
			 */

			in.thenClose(); /* terminated */
		}
	}
	
	
}
