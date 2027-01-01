package com.s8.core.web.helium.ssl.std;

import java.io.IOException;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslPhase;


/**
 *
 * 
 * 
 * @author pc
 */
public class StdSslConnection extends SslConnection {


	/**
	 * Largest TLS record accepted from the peer. The standard allows 16 KB of data per
	 * record, and most clients use it for their uploads: a lower value closes their
	 * connection. This is the default of Java: a higher value accepts nothing more, and
	 * makes the buffers of each connection larger.
	 */
	public final static int INBOUND_TARGET_PACKET_SIZE = 16709;

	/**
	 * Largest TLS record sent for application data. A record can only be decrypted once
	 * complete, so small ones let phones on slow networks start sooner.
	 */
	public final static int OUTBOUND_TARGET_PACKET_SIZE = 4096; // 2^12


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
	 * With the default size for the records sent
	 */
	public StdSslConnection(HeConnection rxConnection, SSLEngine engine, boolean isServerSide, boolean isVerbose) {
		this(rxConnection, engine, isServerSide, OUTBOUND_TARGET_PACKET_SIZE, isVerbose);
	}


	/**
	 * @param outboundPacketSize maximum size of the records sent
	 * @throws IOException 
	 */
	public StdSslConnection(HeConnection rxConnection, SSLEngine engine, boolean isServerSide, int outboundPacketSize, boolean isVerbose) {
		super(rxConnection);


		this.engine = engine;

		int networkBufferSize = engine.getSession().getPacketBufferSize();
		int applicationBufferSize = engine.getSession().getApplicationBufferSize();

		this.isVerbose = isVerbose;
		// configuration
		this.isServerSide = isServerSide;

		inbound = new StdSslInbound(this, rxConnection.getInbound(), networkBufferSize, applicationBufferSize, isVerbose);
		outbound = new StdSslOutbound(this, rxConnection.getOutbound(), networkBufferSize, applicationBufferSize, outboundPacketSize, isVerbose);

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

	

	
	/**
	 * An SSL close_notify message has been caught.
	 * This method is used by inbound/outbound to trigger a close.
	 * 
	 * This propagates both ways:
	 * <ul>
	 * <li>DOWNWARDS : to the rx layer (we need to close the connection)</li>
	 * <li>UPWARDS : to the handler so it is notified of this closure</li>
	 * </ul> 
	 */
	void onSslInitiatedClosure(HeEvent event) {
		
		/* downward order */
		rxConnection.close();
		
		/* SSL level handling */
		sslDispose();

		isClosed = true;
				
		/* upward notification */
		handler.onClosed(event);
	}
	

	@Override
	public void onClosed(HeEvent event) {

		sslDispose();
		
		/* transmit to higher layer */
		handler.onClosed(event);
		
		/* no further actions since upward moving */
		//steps.add(new Close(this));
	}


	@Override
	public void close() {
		
		/* close this level */
		sslDispose();
		
		/* then propagate downwards */
		rxConnection.close();
	}


	public boolean isClosed() {
		return isClosed;
	}


	private void sslDispose() {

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
