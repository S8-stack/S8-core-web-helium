package com.s8.core.web.helium.ssl.std;

import java.util.concurrent.atomic.AtomicBoolean;

import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

import com.s8.core.web.helium.HeEvent;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

class Wrapper  {
	
	public final StdSslOutbound out;
	

	private final AtomicBoolean isLoopRunning = new AtomicBoolean(false);

	private final Object runLock = new Object();

	private boolean isAnotherRunRequired = false;
	
	
	
	
	public Wrapper(StdSslOutbound outbound) {
		super();
		this.out = outbound;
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

		if (out.isVerbose) {
			System.out.println("[SSL_Inbound] " + out.getName() + " Exiting run...");
			LOG.record(DEBUG, Wrapper.class, null, "SSL_Inbound", out.getName() + " Exiting run...");
		}	

	}


	private boolean run() {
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
				LOG.record(DEBUG, Wrapper.class, null, "SSL_Outbound", out.getName() + " : begin transfer");
			}

			int networkBufferPosition = out.getBufferPosition();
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

				case OK: return true; /* continue */

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					return true; /* continue */

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow(); // will trigger send if
																						// necessary
					if (isSendingRequired) {
						out.send();
						return false; /* stop (asynchronous reboot) */
					} else {
						return true; /* continue */
					}

				case CLOSED:
					out.onSslClosedNotified(); return false; /* stop */

				default: throw new SSLException("Unsupported result status : " + result.getStatus());
				}

			case NEED_UNWRAP:
			case NEED_UNWRAP_AGAIN:

				switch (result.getStatus()) {

				/* before switching to unwrap, release what has been written */
				case OK:

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) { out.send(); }
					out.sslInbound.launchUnwrap();
					return false; /* in any case, stop here */

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) { out.send(); }
					out.sslInbound.launchUnwrap();
					return false; /* in any case, stop here */

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();

					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (isSendingRequired || networkBufferPosition > 0) {
						out.send();
					}
					out.sslInbound.launchUnwrap();
					return false; /* in any case, stop here */

				case CLOSED:
					out.sslInbound.launchUnwrap();
					out.onSslClosedNotified();
					return false; /* stop */

				default: throw new SSLException("Unsupported result status : " + result.getStatus());
				}

				/*
				 * (From java doc): The SSLEngine needs the results of one (or more) delegated
				 * tasks before handshaking can continue.
				 */
			case NEED_TASK:

				switch (result.getStatus()) {

				case OK:
					out.runDelegated();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.send();
					}
					return true; /* continue wrapping */ 

				case BUFFER_UNDERFLOW:
					out.runDelegated();
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.send();
					}
					return true; /* continue wrapping */ 

				case BUFFER_OVERFLOW:
					out.runDelegated();
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0 || isSendingRequired) {
						out.send();
					}
					return true; /* continue wrapping */ 

				case CLOSED:
					out.runDelegated();
					out.onSslClosedNotified();
					return false; /* stop */

				default: throw new SSLException("Unsupported result status : " + result.getStatus());
				
				}

				/*
				 * From java doc: The SSLEngine has just finished handshaking.
				 */
			case FINISHED:

				switch (result.getStatus()) {

				case OK:

					/* in any case wake-up inbound side to notify FINISHED */
					out.sslInbound.launchUnwrap();
					
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.send();
						return false; /* stop here */
					}

					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						return true; /* continue */
					}
					else {
						return false;
					}

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					
					/* in any case wake-up inbound side to notify FINISHED */
					out.sslInbound.launchUnwrap();
					
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.send();
					}
					if (applicationBufferPosition > 0) {
						return true;
					}
					else {
						return false;
					}
					

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					
					/* in any case wake-up inbound side to notify FINISHED */
					out.sslInbound.launchUnwrap();
					
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0 | isSendingRequired) {
						out.send();
					}
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					if (applicationBufferPosition > 0) {
						return true;
					}
					else {
						return false;
					}

				case CLOSED:
					out.onSslClosedNotified();
					return false;

				default: throw new SSLException("Unsupported result status : " + result.getStatus());
				}

			case NOT_HANDSHAKING:
				switch (result.getStatus()) {

				case OK:
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.send(); /* STOP_AND_SEND */
						return false;
					}
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						return true;
					}
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						out.sslInbound.receive();
						return false;
					}

				case BUFFER_UNDERFLOW:
					out.handleApplicationBufferUnderflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (networkBufferPosition > 0) {
						out.send(); /* STOP_AND_SEND */
						return false;
					} /* STOP_AND_SEND */
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						return true;
					}
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						out.sslInbound.receive();
						return false;
					}

				case BUFFER_OVERFLOW:
					boolean isSendingRequired = out.handleNetworkBufferOverflow();
					/*
					 * for any other task than WRAP (accumulating bytes to be sent) send immediately
					 * what's possible
					 */
					if (isSendingRequired || networkBufferPosition > 0) {
						out.send(); /* STOP_AND_SEND */
						return false;
					} /* STOP_AND_SEND */
					/* there are actually APP bytes to wrap and send (and networkBuffer is empty) */
					else if (applicationBufferPosition > 0) {
						return true; /* continue wrapping */
					} /* STOP_AND_SEND */
					/*
					 * everything has been consumed (APP) and transmitted (NET), so try to relaunch
					 * receive
					 */
					else {
						out.sslInbound.receive();
					}

				case CLOSED:
					/* On the outbound side CLOSED should close quietly */
					out.onSslClosedNotified();
					return false;
					
				default: throw new SSLException("Unsupported result status : " + result.getStatus());
				}

			default:
				throw new SSLException("Unsupported case : " + result.getHandshakeStatus());
			}

		} 
		catch (SSLException exception) {
			if (out.isVerbose) {
				System.out.println("[Wrapping]: SSL_Exception causes endpoint to close.");
				exception.printStackTrace();
				LOG.record(EXCEPTION, Wrapper.class, null, "Wrapping", "SSL_Exception causes endpoint to close.", LOG.format(exception));
			}
			// Everything went wrong, so try launching the closing procedure
			out.onSslInterrupted(HeEvent.SSL_ENGINE_EXCEPTION);
			return false;
		}
		catch (RuntimeException exception) {
			if (out.isVerbose) {
				System.out.println("[Wrapping]: SSL_Exception causes endpoint to close.");
				exception.printStackTrace();
				LOG.record(EXCEPTION, Wrapper.class, null, "Wrapping", "SSL_Exception causes endpoint to close.", LOG.format(exception));
			}
			// Everything went wrong, so try launching the closing procedure
			out.onSslInterrupted(HeEvent.SSL_RUNTIME_EXCEPTION);
			return false;
		}
	}

}
