package com.s8.core.web.helium.ssl.std;

import java.io.IOException;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslPhase;
import com.s8.core.web.helium.ssl.in.StdSslInbound;
import com.s8.core.web.helium.ssl.out.StdSslOutbound;


/**
 *
 * 
 * 
 * @author pc
 */
public class StdSslConnection extends SslConnection {


	public final static int TARGET_PACKET_SIZE = 4096; // 2^12


	private boolean isServerSide;

	private SslPhase phase;

	public final SSLEngine engine;


	/**
	 * SSL layer verbosity
	 */
	private boolean isVerbose;


	public boolean isClosed;



	final StdSslInbound inbound;

	final StdSslOutbound outbound;

	private HeConnectionHandler handler;


	/**
	 * @throws IOException 
	 * 
	 * 
	 */
	public StdSslConnection(HeConnection rxConnection, SSLEngine engine, boolean isServerSide, boolean isVerbose) {
		super(rxConnection);


		this.engine = engine;

		int networkBufferSize = engine.getSession().getPacketBufferSize();
		int applicationBufferSize = engine.getSession().getApplicationBufferSize();

		this.isVerbose = isVerbose;
		// configuration
		this.isServerSide = isServerSide;

		inbound = new StdSslInbound(this, rxConnection.getInbound(), networkBufferSize, applicationBufferSize, isVerbose);
		outbound = new StdSslOutbound(this, rxConnection.getOutbound(), networkBufferSize, applicationBufferSize, isVerbose);

		/* mutual linking */
		inbound.sslOutbound = outbound;
		outbound.sslInbound = inbound;
	}


	public void bind(HeConnectionHandler handler) {
		inbound.bind(handler.getInboundHandler());
		outbound.bind(handler.getOutboundHandler());

		//handler.sslConnection = this;
		this.handler = handler;
		handler.onBound();
	}


	public SSLEngine ssl_getEngine() {
		return engine;
	}


	@Override
	public void initialize() {

		/** Initialize controller first to allow settings override */
		handler.initialize();

		phase = SslPhase.CREATION;
		isClosed = false;

		/* initialize bounds */
		inbound.initialize();
		outbound.initialize();

	}


	/**
	 * <p>
	 * Start the endpoint
	 * </p>
	 * <p>
	 * This choice determines who begins the handshaking process as well as which
	 * type of messages should be sent by each party. The method
	 * setUseClientMode(boolean) configures the mode. Once the initial handshaking
	 * has started, an SSLEngine can not switch between client and server modes,
	 * even when performing renegotiations.
	 * </p>
	 * @throws IOException 
	 */
	public void start() throws IOException {
		if(isServerSide) {
			rxConnection.receive();
		}
		else {
			rxConnection.send();
		}
	}



	@Override
	public void send() {
		rxConnection.send();
	}



	public void onResult(SSLEngineResult result) {
		phase = phase.transition(result);
	}


	/**
	 * 
	 * @return
	 */
	public boolean isHandshaking() {
		return phase == SslPhase.INITIAL_HANDSHAKE || phase == SslPhase.REHANDSHAKING;
	}


	public boolean SSL_isVerbose() {
		return isVerbose;
	}

	public boolean isServerSide() {
		return isServerSide;
	}


	@Override
	public void receive() {
		rxConnection.receive();
	}
	
	
	
	/**
	 * An SSL close_notify message has been caught. This propagates both ways:
	 * <ul>
	 * <li>DOWNWARDS : to the rx layer (we need to close the connection)</li>
	 * <li>UPWARDS : to the handler so it is notified of this closure</li>
	 * </ul> 
	 */
	public void onSslClosedNotified() {
		
		/* downward order */
		rxConnection.close();
		
		/* SSL level handling */
		sslClose();
		
		/* upward notification */
		handler.onRemotelyClosed();

		isClosed = true;
	}
	
	
	public void onSslFailed(Exception e) {
		/* downward order */
		rxConnection.close();
		
		/* SSL level handling */
		sslClose();
		
		/* upward notification */
		handler.onFailed(e);

		isClosed = true;
	}
	
	

	@Override
	public void close() {
		
		/* close this level */
		sslClose();
		
		/* then propagate downwards */
		rxConnection.close();
		isClosed = true;
	}


	public boolean isClosed() {
		return isClosed;
	}


	@Override
	public HeInboundHandler getInboundHandler() {
		return inbound;
	}


	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outbound;
	}


	@Override
	public HeInbound getInbound() {
		return inbound;
	}


	@Override
	public HeOutbound getOutbound() {
		return outbound;
	}


	@Override
	public void onBound() {
		/* nothing to do */
	}


	@Override
	public void onRemotelyClosed() {

		sslClose();
		
		/* transmit to higher layer */
		handler.onRemotelyClosed();

		/* no further actions since upward moving */
		//steps.add(new Close(this));
	}

	@Override
	public void onFailed(Exception exception) {

		sslClose();
		isClosed = true;
		
		/* transmit to higher layer */
		handler.onFailed(exception);

		

		/* no further actions since upward moving */
		//steps.add(new Close(this));
	}


	private void sslClose() {

		try {
			engine.closeInbound();
		} catch (SSLException e) {
			// e.printStackTrace();
			// --> javax.net.ssl.SSLException: closing inbound before receiving peer's
			// close_notify
			// We don't care...
		}


		engine.closeOutbound();

		isClosed = true;
	}
}
