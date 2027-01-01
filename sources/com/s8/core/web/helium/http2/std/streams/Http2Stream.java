package com.s8.core.web.helium.http2.std.streams;

import static com.s8.core.web.helium.http2.std.InternalMessage.OK;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.util.List;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.in.InboundFlowControlHandler;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;
import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.out.OutboundFlowControlHandler;
import com.s8.core.web.helium.http2.std.out.ProcessResponse;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;

public class Http2Stream {
	
	public final static int CONNECTION_LEVEL_ID = 0x00;
	

	public final StdHttp2Connection connection;
	
	/**
	 * 
	 * <h1>5.1.1. Stream Identifiers</h1>
	 * <p>
	 * Streams are identified with an unsigned 31-bit integer. Streams initiated by
	 * a client MUST use odd-numbered stream identifiers; those initiated by the
	 * server MUST use even-numbered stream identifiers. A stream identifier of zero
	 * (0x0) is used for connection control messages; the stream identifier of zero
	 * cannot be used to establish a new stream.
	 * 
	 * HTTP/1.1 requests that are upgraded to HTTP/2 (see Section 3.2) are responded
	 * to with a stream identifier of one (0x1). After the upgrade completes, stream
	 * 0x1 is "half-closed (local)" to the client. Therefore, stream 0x1 cannot be
	 * selected as a new stream identifier by a client that upgrades from HTTP/1.1.
	 * 
	 * The identifier of a newly established stream MUST be numerically greater than
	 * all streams that the initiating endpoint has opened or reserved. This governs
	 * streams that are opened using a HEADERS frame and streams that are reserved
	 * using PUSH_PROMISE. An endpoint that receives an unexpected stream identifier
	 * MUST respond with a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
	 * 
	 * The first use of a new stream identifier implicitly closes all streams in the
	 * "idle" state that might have been initiated by that peer with a lower-valued
	 * stream identifier. For example, if a client sends a HEADERS frame on stream 7
	 * without ever sending a frame on stream 5, then stream 5 transitions to the
	 * "closed" state when the first frame for stream 7 is sent or received.
	 * 
	 * Stream identifiers cannot be reused. Long-lived connections can result in an
	 * endpoint exhausting the available range of stream identifiers. A client that
	 * is unable to establish a new stream identifier can establish a new connection
	 * for new streams. A server that is unable to establish a new stream identifier
	 * can send a GOAWAY frame so that the client is forced to open a new connection
	 * for new streams.
	 * </p>
	 * @param identifer
	 * @return
	 * @throws HTTP2_ProtocolException 
	 */
	public final int identifier;

	private HTTP2_StreamState state;


	public final Http2Outbound outbound;
	
	public final InboundFlowControlHandler inboundFlowControl;
	
	public final OutboundFlowControlHandler outboundFlowControl;
	
	public Http2Stream previous;

	public Http2Stream next;

	/**
	 * message in the process of being received
	 */
	private Http2Request receivedMessage;


	/**
	 * value of the content-length header, -1 if none
	 */
	private long declaredLength = -1;

	/**
	 * length of the data received so far
	 */
	private long receivedLength = 0;


	/**
	 * memory used by the data received so far, as counted by the connection
	 */
	private long retainedSize = 0;


	public Http2Stream(StdHttp2Connection connection, int identifier, int initialWindowSize) {
		super();
		this.connection = connection;
		this.identifier = identifier;
		
		this.outbound = connection.outbound;
		
		boolean isVerbose = connection.HTTP2_isVerbose();
		/* what the peer may send is ruled by OUR settings */
		this.inboundFlowControl = new InboundFlowControlHandler(identifier, outbound.settings.getInitialWindowSize(), isVerbose);
		this.inboundFlowControl.bindOutbound(outbound);
		this.outboundFlowControl = new OutboundFlowControlHandler(identifier, initialWindowSize, isVerbose);
		

		/* 
		 * [RFC-7540] All streams start in the "idle" state.
		 */
		state = HTTP2_StreamState.IDLE;
	}

	public int getIdentifier() {
		return identifier;
	}

	public synchronized void setState(HTTP2_StreamState state) {
		this.state = state;
	}

	public HTTP2_StreamState getState() {
		return state;
	}

	
	
	/**
	 * 
	 * @param headers the complete list of headers of the message
	 * @return OK or an error
	 */
	public int pushHeaders(List<Http2RequestHeader> headers) {

		receivedMessage = new Http2Request(this);

		for(Http2RequestHeader header : headers) {
			if(header.matchName(Http2HeaderField.CONTENT_LENGTH.nameBytes)) {
				long length = parseContentLength(header.value);
				if(length < 0 || (declaredLength >= 0 && length != declaredLength)) {
					return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
				}
				declaredLength = length;
			}
			receivedMessage.setHeader(header);
		}
		return OK;
	}


	/**
	 * @return -1 if invalid
	 */
	private static long parseContentLength(String value) {
		int n = value.length();
		if(n == 0 || n > 18) { return -1; }
		for(int i = 0; i < n; i++) {
			char c = value.charAt(i);
			if(c < '0' || c > '9') { return -1; }
		}
		return Long.parseLong(value);
	}


	public int pushData(LinkedBytes fragment) {
		if(receivedMessage == null) {
			return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
		}

		/* an empty frame is only useful for showing that there is a (void) body */
		if(fragment.length > 0 || receivedMessage.getDataFragmentHead() == null) {
			receivedMessage.appendDataFragment(fragment);
		}
		receivedLength += fragment.length;

		if(declaredLength >= 0 && receivedLength > declaredLength) {
			return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
		}
		return OK;
	}


	public long getDeclaredLength() {
		return declaredLength;
	}


	public long getRetainedSize() {
		return retainedSize;
	}

	public void setRetainedSize(long size) {
		this.retainedSize = size;
	}


	public synchronized boolean isClosed() {
		return state == HTTP2_StreamState.CLOSED;
	}

	public void close() {

	}

	/**
	 * The peer has sent everything (END_STREAM): this is when the message is
	 * delivered, once and only once for a stream.
	 * 
	 * @return OK or an error
	 */
	public int remoteClose() {
		setState(HTTP2_StreamState.REMOTE_HALF_CLOSED);

		if(declaredLength >= 0 && receivedLength != declaredLength) {
			return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
		}

		Http2Request message = receivedMessage;
		receivedMessage = null;
		connection.onMessageReceived(message);
		return OK;
	}


	/**
	 * The stream has been cancelled (by the peer or by this side)
	 */
	public void onReset(int errorCode) {
		setState(HTTP2_StreamState.CLOSED);
		receivedMessage = null;
		connection.removeStream(identifier);
	}


	public final static int OUTFLOW_DATA_BUFFER_SIZE = 16384;


	public void sendMessage(Http2Response response) throws IOException {
		outbound.pushOp(new ProcessResponse(outbound, response));
	}


	public void setPriority(boolean isExclusive, int streamDependency, int weight) {
		// TODO implement priority queue in HTTP2_Outbound and use priority information
	}

	/**
	 * 
	 * @param windowSizeIncrement
	 * @return OK or an error
	 */
	public int updateWindowSize(int windowSizeIncrement) {
		
		/* notify flow control for this stream */
		int result = outboundFlowControl.updateWindowSize(windowSizeIncrement);
		
		/* try to resume sending */
		connection.resumeSending();
		
		return result;
	}
	
	
}
