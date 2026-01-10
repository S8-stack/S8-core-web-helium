package com.s8.core.web.helium.http2.v2.streams;

import com.s8.core.web.helium.http2.v2.Http2ConnectionV2;

/**
 * 
 * @author pc
 *
 */
public class HTTP2_StreamMapping {

	
	

	private Http2ConnectionV2 connection;

	

	/**
	 * hard-coded max (so ignoring settings which is default to advertising of 128
	 * ) for the sake of simplicity (binary operation enabled)
	 */
	public final static int NB_BUCKETS = 256;
	
	
	private Bucket[] buckets = new Bucket[NB_BUCKETS];
	
	/**
	 * highest strem identifier so far
	 */
	private int highestIdentifier;
	
	
	public boolean isVerbose;
	
	public HTTP2_StreamMapping(Http2ConnectionV2 connection, boolean isVerbose) {
		super();
		this.connection = connection;
		this.isVerbose = isVerbose;
	}
	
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
	public Http2Stream get(int identifier) {
		
		
		int i = identifier & 0xff;
		Bucket bucket = buckets[i];
		if(bucket==null) {
			bucket = new Bucket(connection);
			buckets[i] = bucket;
		}
		
	
		Http2Stream stream = bucket.get(identifier);
		
		// update highest identifier
		highestIdentifier = Math.max(identifier, highestIdentifier);
		return stream;
	}
	
}
