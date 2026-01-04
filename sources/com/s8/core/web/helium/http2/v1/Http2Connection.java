package com.s8.core.web.helium.http2.v1;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.v1.frames.HTTP2_Frame;
import com.s8.core.web.helium.http2.v1.hpack.HPACK_Context;
import com.s8.core.web.helium.http2.v1.hpack.HPACK_Decoder;
import com.s8.core.web.helium.http2.v1.hpack.HPACK_Encoder;
import com.s8.core.web.helium.http2.v1.in.Http2Inbound;
import com.s8.core.web.helium.http2.v1.messages.HTTP2_Message;
import com.s8.core.web.helium.http2.v1.out.Http2Outbound;
import com.s8.core.web.helium.http2.v1.settings.Http2SettingsV1;
import com.s8.core.web.helium.http2.v1.streams.HTTP2_Stream;
import com.s8.core.web.helium.http2.v1.streams.HTTP2_StreamMapping;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;


/**
 * 
 * @author pc
 *
 */
public class Http2Connection implements SslConnectionHandler {
	
	final SslConnection sslConnection;
	
	private Http2ConnectionController controller;

	private HPACK_Context hpackContext;

	private final Http2Inbound inbound;

	private final Http2Outbound outbound;


	/**
	 * connection level error
	 */
	public HTTP2_Error error = HTTP2_Error.NO_ERROR;

	private HTTP2_StreamMapping streamMapping;

	public Http2SettingsV1 settings = new Http2SettingsV1();

	private HPACK_Decoder decoder;

	private HPACK_Encoder encoder;
	
	
	/**
	 * the window size
	 */
	public long windowSize = 0;

	private boolean isServerSide;
	
	private boolean isVerbose;

	
	/**
	 * 
	 * @param name
	 * @param isServerSide
	 * @param hpackContext
	 * @param configuration
	 */
	public Http2Connection(SslConnection sslConnection, String name, boolean isServerSide, HPACK_Context hpackContext, Http2Configuration config) {
		super();
		
		this.sslConnection = sslConnection;
		this.isServerSide = isServerSide;
		this.hpackContext = hpackContext;
		
		
		isVerbose = config.isHTTP2Verbose;

		// save context
		decoder = new HPACK_Decoder(
				hpackContext, 
				settings.headerTableSize, 
				config.isHPACKVerbose);

		encoder = new HPACK_Encoder(
				hpackContext, 
				settings.headerTableSize, 
				config.isHuffmanEncoding, 
				config.isHPACKVerbose);

		streamMapping = new HTTP2_StreamMapping(this, isVerbose);
		
		
		inbound = new Http2Inbound(name, this, sslConnection.getInbound(), isVerbose);
		outbound = new Http2Outbound(name, this, sslConnection.getOutbound(), isVerbose);
		
		/* cross referencing */
		inbound.outbound = outbound;
		outbound.inbound = inbound;
	}

	public void bind(Http2ConnectionController controller) {
		
		controller.connection = this;
		this.controller = controller;
		controller.onBound();
		
	}
	
	

	/*
	@Override
	public abstract HTTP2_Endpoint getEndpoint();
	*/
	@Override
	public void initialize() {
		
		/** Initialize controller first to allow settings override */
		controller.initialize();
		
	
		/* bind HTTP2_level of inbound/outbound */
		inbound.initialize();
		outbound.initialize();		
		
		/* Initialize connection by sending SETTINGS Frame */
		outbound.push(settings.getFrame());
		
		
		
	}
	


	public HPACK_Encoder getEncoder() {
		return encoder;
	}

	public HPACK_Decoder getDecoder() {
		return decoder;
	}

	public Http2SettingsV1 getSettings() {
		return settings;
	}

	public boolean parse(ByteBuffer buffer) {
		return false;
	}

	public HTTP2_Stream getStream(int identifier) {
		return streamMapping.get(identifier);
	}



	/**
	 *  <h1>Connection Error Handling</h1>
	 *  <p>
	 *  A connection error is any error that prevents further processing of 
	 *  the frame layer or corrupts any connection state.
	 *  </p>
	 *  <p>
	 *  An endpoint that encounters a connection error SHOULD first send a 
	 *  GOAWAY frame (Section 6.8) with the stream identifier of the last
	 *  stream that it successfully received from its peer. The GOAWAY frame 
	 *  includes an error code that indicates why the connection is 
	 *  terminating. <b>After sending the GOAWAY frame for an error condition, 
	 *  the endpoint MUST close the TCP connection.</b>
	 *  </p>
	 *  <p>
	 *  It is possible that the GOAWAY will not be reliably received by the 
	 *  receiving endpoint ([RFC7230], Section 6.6 describes how an immediate 
	 *  connection close can result in data loss). In the event of a connection 
	 *  error, GOAWAY only provides a best-effort attempt to communicate with 
	 *  the peer about why the connection is being terminated.
	 *  </p>
	 *  <p>
	 *  An endpoint can end a connection at any time. In particular, an endpoint 
	 *  MAY choose to treat a stream error as a connection error. Endpoints SHOULD 
	 *  send a GOAWAY frame when ending a connection, providing that circumstances 
	 *  permit it.
	 *  </p>
	 * @param error
	 * @return a flag indicating if the I/O is stopped
	 */
	public boolean onError(HTTP2_Error error) {

		// report error
		this.error = error;

		//parsing is altered, so stop it (see above)
		return true;
	}



	/**
	 * <p>
	 * This method MUST NOT be made thread-safe since encapsulated into thread-safe
	 * code at <code>RxConnection</code> level, thanks to Rx pull/pushOps internal
	 * blocks (where <code>HTTP2_onMessageReceived</code> is called) methods are
	 * thread-safe thanks to CAS
	 * </p>
	 * 
	 * @param frame
	 */
	public void onMessageReceived(HTTP2_Message message) {
		controller.onMessageReceived(message);
	}



	
	public void close() {

		// close SSL
		sslConnection.ssl_close();

		if(HTTP2_isVerbose()) {
			System.out.println("[HTTP2_Connection] A close has been notified");
		}
	}


	
	public boolean HTTP2_isVerbose() {
		return isVerbose;
	}


	public void resumeSending() {
		sslConnection.resume();
	}


	public void send(HTTP2_Frame frame) {
		outbound.push(frame);
	}


	public HPACK_Context HPACK_getContext() {
		return hpackContext;
	}

	@Override
	public void onBound() {
		/* not used */
	}

	@Override
	public SslInboundHandler getSslInboundHandler() {
		return inbound;
	}

	@Override
	public SslOutboundHandler getSslOutboundHandler() {
		return outbound;
	}

	public boolean isServerSide() {
		return isServerSide;
	}

	@Override
	public SslConnection getSslConnection() {
		return sslConnection;
	}

	
}
