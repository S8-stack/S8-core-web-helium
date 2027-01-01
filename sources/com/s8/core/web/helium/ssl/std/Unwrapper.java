package com.s8.core.web.helium.ssl.std;

import java.util.concurrent.atomic.AtomicBoolean;

import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

import com.s8.core.web.helium.HeEvent;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

class Unwrapper  {

	public final StdSslInbound in;
	
	

	private final AtomicBoolean isLoopRunning = new AtomicBoolean(false);

	private final Object runLock = new Object();

	private boolean isAnotherRunRequired = false;
	
	
	public Unwrapper(StdSslInbound inbound) {
		super();
		this.in = inbound;
	}
	
	/**
	 * 
	 */
	void launch() {

		synchronized (runLock) {
			isAnotherRunRequired = true;
		}

		if(isLoopRunning.compareAndSet(false, true)) {

			/* we passed successfully, so we remove our request for another run, to prevent spurious ones */
			synchronized (runLock) {
				isAnotherRunRequired = false;
			}
			
			while (isLoopRunning.get()) {

				boolean hasAnotherStep = run();

				synchronized (runLock) { 
					isLoopRunning.set(hasAnotherStep || isAnotherRunRequired);
					isAnotherRunRequired = false;
				}
			}
		}

		if (in.isVerbose) {
			System.out.println("[SSL_Inbound] " + in.getName() + " Exiting run...");
			LOG.record(DEBUG, Unwrapper.class, null, "SSL_Inbound", in.getName() + " Exiting run...");
		}	

	}
	
	
	public boolean run() {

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
				case OK: return true;

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivedRequired = in.handleNetworkBufferUnderflow();
					if(isReceivedRequired) {
						in.rxInbound.receive();
						return false;	
					}
					else {
						return true;
					}

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					return true;

				/* this side has been closed (close_notify received), so hard close */
				case CLOSED: in.onSslClosedNotified(); return false;

				default: throw new SSLException("Unsupported SSLResult status");
				}

			case NEED_WRAP:

				switch (result.getStatus()) {

				/* not need to continue */
				/* launch outbound side, do not add a loop */
				case OK: 
					in.sslOutbound.launchWrap();
					return false; /* stop */

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivedRequired = in.handleNetworkBufferUnderflow();
					in.sslOutbound.launchWrap();
					if(isReceivedRequired) {
						in.rxInbound.receive();
					}
					return false; /* stop */

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					in.sslOutbound.launchWrap();
					return false; /* stop */

				/* this side has been closed, so initiate closing */
				case CLOSED: in.onSslClosedNotified(); return false; /* stop */

				default: throw new SSLException("Unsupported SSLResult status");
				}

				/*
				 * (From java doc): The SSLEngine needs the results of one (or more) delegated
				 * tasks before handshaking can continue.
				 */
			case NEED_TASK:
				switch (result.getStatus()) {

				/* handle delegated task */
				case OK: in.runDelegated(); return true;

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					in.runDelegated();
					boolean isReceivedRequired = in.handleNetworkBufferUnderflow();
					if(isReceivedRequired) {
						in.rxInbound.receive();
						return false;
					}
					else {
						return true;
					}

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.runDelegated();
					in.handleApplicationBufferOverflow();
					return true;

				/* this side has been closed, so initiate closing */
				case CLOSED: in.onSslClosedNotified(); return false; /* stop */

				default: throw new SSLException("Unsupported SSLResult status");
				}

				/*
				 * From java doc: The SSLEngine has just finished handshaking.
				 */
			case FINISHED:

				switch (result.getStatus()) {

				case OK:
					in.sslOutbound.launchWrap();
					if(in.rxInbound.hasRemaingNetworkBytes()) {
						return true;
					}
					else {
						/* continue if something is left to read from network */
						in.rxInbound.receive();
						return false; /* stop, asynchronous */
					}
					

				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivingRequired = in.handleNetworkBufferUnderflow();
					if (isReceivingRequired) {
						in.rxInbound.receive();
						return false; /* stop, asynchronous */
					}
					else {
						return true;
					}
					/*
					else if(in.rxInbound.hasRemaingNetworkBytes()){ in.thenUnwrap(); in.thenWrap(); }
					else { in.thenReceive(); in.thenWrap(); }// continue is something is left to read from network 
					break;
					*/
					
					/* continue wrapping, because no additional I/O call involved */
				
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					return true; /* retry unwrapping */

				/* this side has been closed, so initiate closing */
				case CLOSED: in.onSslClosedNotified(); return false; /* terminated */

				default: throw new SSLException("Unsupported SSLResult status");
				}

			case NOT_HANDSHAKING:

				switch (result.getStatus()) {

				case OK:
					if(in.rxInbound.hasRemaingNetworkBytes()) { return true; }
					else { in.rxInbound.receive(); return false; } /* continue is something is left to read from network */
					
				/* stop the flow, because need to pump more data */
				case BUFFER_UNDERFLOW:
					boolean isReceivingRequired = in.handleNetworkBufferUnderflow();
					if (isReceivingRequired) { in.rxInbound.receive(); return false; } /* stop to wait for entword data */
					else if(in.rxInbound.hasRemaingNetworkBytes()) { return true; }
					else { return true; }

					/* continue wrapping, because no additional I/O call involved */
				case BUFFER_OVERFLOW:
					in.handleApplicationBufferOverflow();
					/* retry: the record is already there, the peer has no reason to send more */
					return true;
					
				/* this side has been closed, so initiate closing */
				case CLOSED: in.onSslClosedNotified(); return false;
				
				default: throw new SSLException("Unsupported SSLResult status");
				}

			default: throw new SSLException("Unsupported case : " + result.getHandshakeStatus());

			}

		} 
		catch (SSLException exception) {

			

			if (in.isVerbose) {
				exception.printStackTrace();
				
				// analyze exception as much as possible

				byte[] bytes = in.rxInbound.purgeBytes();

				System.out.println("Try casting to plain text: " + new String(bytes));
				LOG.record(EXCEPTION, Unwrapper.class, null, "SSL_Inbound", LOG.format(exception), "Try casting to plain text: " + new String(bytes));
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

			in.onSslInterrupted(HeEvent.SSL_ENGINE_EXCEPTION);
			return false;
		}
		catch (RuntimeException exception) {

			if (in.isVerbose) {
				exception.printStackTrace();
				
				// analyze exception as much as possible

				byte[] bytes = in.rxInbound.purgeBytes();

				System.out.println("Try casting to plain text: " + new String(bytes));
				LOG.record(EXCEPTION, Unwrapper.class, null, "SSL_Inbound", LOG.format(exception), "Try casting to plain text: " + new String(bytes));
			}

			in.onSslInterrupted(HeEvent.SSL_RUNTIME_EXCEPTION);
			return false;
		}
	}
	
	
}
