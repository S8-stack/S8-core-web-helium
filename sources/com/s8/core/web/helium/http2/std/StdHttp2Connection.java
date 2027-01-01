package com.s8.core.web.helium.http2.std;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_RESET;
import com.s8.core.web.helium.http2.std.streams.HTTP2_StreamState;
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
	public com.s8.core.web.helium.http2.HTTP2_Error error = com.s8.core.web.helium.http2.HTTP2_Error.NO_ERROR;

	/**
	 * Server side: streams from the reception of the request to the end of the
	 * response. All the others are either idle (identifier above
	 * {@link #lastPeerStreamIdentifier}) or closed, and nothing is kept for them.
	 */
	private final Map<Integer, Http2Stream> streamMap;

	/** highest stream identifier used by the client so far (server side) */
	private int lastPeerStreamIdentifier = 0;

	private final Http2Configuration configuration;

	private final EventRateLimiter streamResets;

	private final EventRateLimiter controlFrames;

	/** memory used by the bodies received, for the requests not answered yet */
	private long retainedSize = 0;

	/** has received at least a request */
	private boolean hasReceivedRequest = false;

	/** has received something useful since the timeout was armed */
	private boolean hasProgressed = false;

	private boolean isTimeoutArmed = false;

	/**
	 * Estimated cost in memory of a fragment of data, in addition to its bytes:
	 * counting only the bytes would make many tiny DATA frames almost free.
	 */
	private final static int FRAGMENT_OVERHEAD = 64;



	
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

		

		

		streamMap = new ConcurrentHashMap<Integer, Http2Stream>();
		
		this.configuration = config;
		this.streamResets = new EventRateLimiter(config.maxStreamResets);
		this.controlFrames = new EventRateLimiter(config.maxControlFrames);
		
		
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
		
		/* includes the time taken by the layers below, such as the TLS handshake */
		updateTimeout(false);
		
		
	}
	

	public boolean parse(ByteBuffer buffer) {
		return false;
	}

	
	/* <streams> */
	
	/**
	 * @return the stream, or null if it is idle or closed: peers mention any
	 *         identifier they want, so this method never creates a stream.
	 */
	public Http2Stream getStream(int identifier) {
		return streamMap.get(identifier);
	}
	
	public void removeStream(int identifier) {
		Http2Stream stream = streamMap.remove(identifier);
		if(stream != null) { release(stream); }
	}


	/**
	 * @return true if the frames of a response are useless, because its stream has been reset
	 */
	public boolean isStreamDropped(int identifier) {
		return !streamMap.containsKey(identifier);
	}


	private void release(Http2Stream stream) {
		retainedSize -= stream.getRetainedSize();
		stream.setRetainedSize(0);
	}


	private static int error(int code) {
		return InternalMessage.THROW_ERROR | (code << 8);
	}


	private static boolean isError(int result) {
		return (result & 0xff) == InternalMessage.THROW_ERROR;
	}


	/**
	 * A complete header block has been received
	 * 
	 * @return OK or an error
	 */
	public int onHeadersReceived(int identifier, List<Http2RequestHeader> headers, boolean isEndOfStream) {

		hasProgressed = true;

		Http2Stream stream = streamMap.get(identifier);

		/* trailers */
		if(stream != null) {
			if(stream.getState() != HTTP2_StreamState.OPEN) { return error(HTTP2_Error.STREAM_CLOSED); }
			if(!isEndOfStream) { return error(HTTP2_Error.PROTOCOL_ERROR); }
			return endRequest(stream);
		}

		/* RFC 7540/5.1.1: odd numbers for a client, always increasing */
		if((identifier & 1) == 0) { return error(HTTP2_Error.PROTOCOL_ERROR); }
		if(identifier <= lastPeerStreamIdentifier) { return error(HTTP2_Error.STREAM_CLOSED); }
		lastPeerStreamIdentifier = identifier;
		hasReceivedRequest = true;

		if(streamMap.size() >= outbound.settings.getMaxConcurrentStreams()) {
			return sendReset(identifier, HTTP2_Error.REFUSED_STREAM);
		}

		stream = new Http2Stream(this, identifier, inbound.settings.getInitialWindowSize());
		stream.setState(HTTP2_StreamState.OPEN);
		streamMap.put(identifier, stream);

		int result = stream.pushHeaders(headers);
		if(isError(result)) { return result; }

		if(stream.getDeclaredLength() > configuration.maxRequestBodySize) {
			stream.onReset(HTTP2_Error.CANCEL);
			return sendReset(identifier, HTTP2_Error.CANCEL);
		}

		return isEndOfStream ? endRequest(stream) : InternalMessage.OK;
	}


	/**
	 * 
	 * @param fragment      the data
	 * @param payloadLength the size of the frame, padding included
	 * @return OK or an error
	 */
	public int onDataReceived(int identifier, LinkedBytes fragment, int payloadLength, boolean isEndOfStream) {

		if(payloadLength > 0) {
			inbound.flowControl.onReceived(payloadLength);
		}
		if(fragment.length > 0) {
			hasProgressed = true;
		}
		else if(!isEndOfStream && !controlFrames.accept()) {
			return error(HTTP2_Error.ENHANCE_YOUR_CALM);
		}

		Http2Stream stream = streamMap.get(identifier);
		if(stream == null) {
			/* data still in flight when the stream was reset are ignored */
			return isIdle(identifier) ? error(HTTP2_Error.PROTOCOL_ERROR) : InternalMessage.OK;
		}
		if(stream.getState() != HTTP2_StreamState.OPEN) { return error(HTTP2_Error.STREAM_CLOSED); }

		long size = payloadLength + FRAGMENT_OVERHEAD;
		if(retainedSize + size > configuration.maxRequestBodySize + FRAGMENT_OVERHEAD) {
			stream.onReset(HTTP2_Error.CANCEL);
			return sendReset(identifier, HTTP2_Error.CANCEL);
		}
		retainedSize += size;
		stream.setRetainedSize(stream.getRetainedSize() + size);

		int result = stream.pushData(fragment);
		if(isError(result)) { return result; }

		if(isEndOfStream) { return endRequest(stream); }

		/* let the client continue */
		if(payloadLength > 0) { stream.inboundFlowControl.onReceived(payloadLength); }
		return InternalMessage.OK;
	}


	private int endRequest(Http2Stream stream) {
		/*
		 * The body is counted until the response is sent (see removeStream): otherwise, a
		 * client could pile up requests that the application is slow to process.
		 */
		return stream.remoteClose();
	}


	private boolean isIdle(int identifier) {
		return (identifier & 1) == 0 || identifier > lastPeerStreamIdentifier;
	}


	/**
	 * @return an error if the client makes too many streams fail
	 */
	private int sendReset(int identifier, int errorCode) {
		if(!streamResets.accept()) { return error(HTTP2_Error.ENHANCE_YOUR_CALM); }
		outbound.pushOp(new SendFrame_RESET(outbound, identifier, errorCode));
		return InternalMessage.OK;
	}


	/**
	 * RST_STREAM received
	 * 
	 * @return OK or an error
	 */
	public int onResetReceived(int identifier, int errorCode) {
		if(isServerSide) {
			if(isIdle(identifier)) { return error(HTTP2_Error.PROTOCOL_ERROR); }
			if(!streamResets.accept()) { return error(HTTP2_Error.ENHANCE_YOUR_CALM); }
		}
		Http2Stream stream = getStream(identifier);
		if(stream != null) {
			stream.onReset(errorCode);

			/* the response of this stream might be the one waiting for its window */
			resumeSending();
		}
		return InternalMessage.OK;
	}


	/**
	 * WINDOW_UPDATE received for a stream
	 * 
	 * @return OK or an error
	 */
	public int onWindowUpdateReceived(int identifier, int increment) {
		Http2Stream stream = getStream(identifier);
		if(stream != null) { return stream.updateWindowSize(increment); }
		return isServerSide && isIdle(identifier) ? error(HTTP2_Error.PROTOCOL_ERROR) : InternalMessage.OK;
	}


	/**
	 * PING, SETTINGS... received
	 * 
	 * @return an error if there are too many of them
	 */
	public int onControlFrameReceived() {
		return !isServerSide || controlFrames.accept() ? InternalMessage.OK : error(HTTP2_Error.ENHANCE_YOUR_CALM);
	}


	/**
	 * The last frame of a message has been written
	 */
	public void onEndOfStreamSent(int identifier) {
		Http2Stream stream = streamMap.get(identifier);
		if(stream != null) {
			stream.setState(HTTP2_StreamState.CLOSED);
			removeStream(identifier);
		}
	}


	/**
	 * Called each time bytes have been received. Nothing is armed while the
	 * connection is idle between two requests: sessions of the upper layers live on
	 * it.
	 * 
	 * @param isFramePending true if a frame or a header block is incomplete
	 */
	public void updateTimeout(boolean isFramePending) {
		if(!isServerSide) { return; }

		boolean isPending = !hasReceivedRequest || isFramePending;
		if(!isPending) {
			for(Http2Stream stream : streamMap.values()) {
				if(stream.getState() == HTTP2_StreamState.OPEN) { isPending = true; break; }
			}
		}

		if(!isPending) {
			if(isTimeoutArmed) { handledConnection.disarmTimeout(); }
			isTimeoutArmed = false;
		}
		else if(!isTimeoutArmed || hasProgressed) {
			handledConnection.armTimeout(configuration.requestTimeout);
			isTimeoutArmed = true;
		}
		hasProgressed = false;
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
	public boolean onError(com.s8.core.web.helium.http2.HTTP2_Error error) {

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
