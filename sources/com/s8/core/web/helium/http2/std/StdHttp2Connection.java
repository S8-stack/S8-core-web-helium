package com.s8.core.web.helium.http2.std;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.http2.HTTP2_Error;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


/**
 * 
 * @author pc
 *
 */
public class StdHttp2Connection implements HeConnectionHandler {
	
	private final HeConnection handledConnection;
	
	private StdHttp2ConnectionController controller;


	public final Http2Inbound inbound;

	public final Http2Outbound outbound;


	/**
	 * connection level error
	 */
	public HTTP2_Error error = HTTP2_Error.NO_ERROR;

	private final Map<Integer, Http2Stream> streamMap;



	
	private boolean isServerSide;
	
	private boolean isVerbose;

	
	/**
	 * 
	 * @param name
	 * @param isServerSide
	 * @param hpackContext
	 * @param configuration
	 */
	public StdHttp2Connection(HeConnection connection, String name, boolean isServerSide, Http2Configuration config) {
		super();
		this.handledConnection = connection;
		this.isServerSide = isServerSide;
		
		
		isVerbose = config.isHTTP2Verbose;

		

		

		streamMap = new HashMap<Integer, Http2Stream>();
		
		
		inbound = new Http2Inbound(name, this, connection.getInbound(), config);
		outbound = new Http2Outbound(name, this, connection.getOutbound(), config);
		
		/* cross referencing */
		inbound.bindOutbound(outbound);
		outbound.bindInbound(inbound);
	}

	public void bind(StdHttp2ConnectionController controller) {
		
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
		
		
	}
	

	public boolean parse(ByteBuffer buffer) {
		return false;
	}

	
	/* <streams> */
	
	public Http2Stream getStream(int identifier) {
		return streamMap.computeIfAbsent(identifier, 
				id -> new Http2Stream(this, id, inbound.settings.getInitialWindowSize()));
	}
	
	public void removeStream(int identifier) {
		streamMap.remove(identifier);
	}

	/* </streams> */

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
	public void onMessageReceived(Http2Request message) {
		controller.onMessageReceived(message);
	}


	/**
	 * the general usage of the is close() method is that it is called by controller or any other higher layres, 
	 * so no need to notify it back to controller.
	 */
	public void close() {
		
		http2Dispose();

		// close SSL
		handledConnection.close();

		if(HTTP2_isVerbose()) {
			System.out.println("[HTTP2_Connection] A close has been notified");
			LOG.record(DEBUG, StdHttp2Connection.class, null, "HTTP2_Connection", "A close has been notified");
		}
	}
	

	/**
	 * Closure has been initiated by the http2 layer
	 */
	public void onHttp2InitiatedClosure(HeEvent event) {

		http2Dispose();
		
		/* propagate downwards to lower layers */
		handledConnection.close();

		/* propagate upwards to controller */
		controller.onClosed(event);

		
		if(HTTP2_isVerbose()) {
			System.out.println("[HTTP2_Connection] A close has been notified");
			LOG.record(DEBUG, StdHttp2Connection.class, null, "HTTP2_Connection", "A close has been notified");
		}
	}

	
	private void http2Dispose() {
		/* nothing to dispose */
	}

	
	public boolean HTTP2_isVerbose() {
		return isVerbose;
	}


	public void resumeSending() {
		handledConnection.resume();
	}




	@Override
	public void onBound() {
		/* not used */
	}

	@Override
	public HeInboundHandler getInboundHandler() {
		return inbound;
	}

	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outbound;
	}

	public boolean isServerSide() {
		return isServerSide;
	}

	@Override
	public void onClosed(HeEvent event) {
		controller.onClosed(event);
	}

	
}
