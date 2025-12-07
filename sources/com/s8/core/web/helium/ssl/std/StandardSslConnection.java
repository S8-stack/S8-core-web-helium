package com.s8.core.web.helium.ssl.std;

import java.io.IOException;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.ssl.SslOutbound;
import com.s8.core.web.helium.ssl.SslPhase;
import com.s8.core.web.helium.ssl.in.StdSslInbound;
import com.s8.core.web.helium.ssl.out.StdSslOutbound;


/**
 *
 * 
 * 
 * @author pc
 */
public class StandardSslConnection implements RxConnectionHandler, SslConnection {


	public final static int TARGET_PACKET_SIZE = 4096; // 2^12

	//private RxWebEndpoint base;
	
	
	final RxConnection rxConnection;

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

	private SslConnectionHandler controller;


	/**
	 * @throws IOException 
	 * 
	 * 
	 */
	public StandardSslConnection(RxConnection connection, SSLEngine engine, boolean isServerSide, boolean isVerbose) {
		super();
		
		
		this.rxConnection = connection;
		
		this.engine = engine;
		
		int networkBufferSize = engine.getSession().getPacketBufferSize();
		int applicationBufferSize = engine.getSession().getApplicationBufferSize();
		
		this.isVerbose = isVerbose;
		// configuration
		this.isServerSide = isServerSide;
		
		inbound = new StdSslInbound(this, connection.getInbound(), networkBufferSize, applicationBufferSize, isVerbose);
		outbound = new StdSslOutbound(this, connection.getOutbound(), networkBufferSize, applicationBufferSize, isVerbose);
		
		/* mutual linking */
		inbound.sslOutbound = outbound;
		outbound.sslInbound = inbound;
	}
	
	
	public void bind(SslConnectionHandler handler) {
		inbound.bind(handler.getSslInboundHandler());
		outbound.bind(handler.getSslOutboundHandler());
		
		//handler.sslConnection = this;
		this.controller = handler;
		handler.onBound();
	}
	

	public SSLEngine ssl_getEngine() {
		return engine;
	}
	
	
	@Override
	public void initialize() {
		
		/** Initialize controller first to allow settings override */
		controller.initialize();
		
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

	
	/**
	 * 
	 */
	@Override
	public void resume() {
		rxConnection.receive();	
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
	public void ssl_close() {
		rxConnection.rx_initiateClosing();
		isClosed = true;
	}


	public boolean isClosed() {
		return isClosed;
	}


	@Override
	public RxInboundHandler getRxInboundHandler() {
		return inbound;
	}


	@Override
	public RxOutboundHandler getRxOutboundHandler() {
		return outbound;
	}


	@Override
	public RxConnection getRxConnection() {
		return rxConnection;
	}


	@Override
	public SslInbound getInbound() {
		return inbound;
	}


	@Override
	public SslOutbound getOutbound() {
		return outbound;
	}
	
	

}
