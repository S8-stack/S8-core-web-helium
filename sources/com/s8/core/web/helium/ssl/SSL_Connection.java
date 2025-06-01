package com.s8.core.web.helium.ssl;

import java.io.IOException;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;

import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;


/**
 *
 * 
 * 
 * @author pc
 */
public class SSL_Connection extends RxConnectionHandler {


	public final static int TARGET_PACKET_SIZE = 4096; // 2^12

	//private RxWebEndpoint base;
	

	private boolean isServerSide;

	private SSL_Phase phase;
	
	SSLEngine engine;


	/**
	 * SSL layer verbosity
	 */
	private boolean isVerbose;


	public boolean isClosed;
	

	
	final SSL_Inbound inbound;
	
	final SSL_Outbound outbound;

	private SSLConnectionHandler handler;


	/**
	 * @throws IOException 
	 * 
	 * 
	 */
	public SSL_Connection(SSLEngine engine, boolean isServerSide, boolean isVerbose) {
		super();
		
		this.engine = engine;
		
		int networkBufferSize = engine.getSession().getPacketBufferSize();
		int applicationBufferSize = engine.getSession().getApplicationBufferSize();
		
		this.isVerbose = isVerbose;
		// configuration
		this.isServerSide = isServerSide;
		
		inbound = new SSL_Inbound(this, networkBufferSize, applicationBufferSize, isVerbose);
		outbound = new SSL_Outbound(this, networkBufferSize, applicationBufferSize, isVerbose);
		
		inbound.sslOutbound = outbound;
		outbound.sslInbound = inbound;
	}
	
	
	public void bind(SSLConnectionHandler handler) {
		inbound.bind(handler.getInboundHandler());
		outbound.bind(handler.getOutboundHandler());
		
		handler.sslConnection = this;
		this.handler = handler;
		handler.onBound();
	}
	

	public SSLEngine ssl_getEngine() {
		return engine;
	}
	
	@Override
	public void onBound() {
		// nothing to do here
	}
	
	
	@Override
	public void initialize() {
		
		phase = SSL_Phase.CREATION;
		isClosed = false;

		
		/* bind bounds */
		inbound.initialize();
		outbound.initialize();
		
		handler.initialize();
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
		return phase == SSL_Phase.INITIAL_HANDSHAKE || phase == SSL_Phase.REHANDSHAKING;
	}


	public boolean SSL_isVerbose() {
		return isVerbose;
	}

	public boolean isServerSide() {
		return isServerSide;
	}

	
	public void ssl_close() {
		rxConnection.rx_initiateClosing();
		isClosed = true;
	}


	public boolean isClosed() {
		return isClosed;
	}


	@Override
	public RxInboundHandler getInboundHandler() {
		return inbound;
	}


	@Override
	public RxOutboundHandler getOutboundHandler() {
		return outbound;
	}

}
