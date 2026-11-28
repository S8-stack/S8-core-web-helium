package com.s8.core.web.helium.http2.client;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;


/**
 * <h1>Http2ClientResponse</h1>
 * <p>
 * Incoming HTTP/2 message of the client (a response), assembled by
 * {@link Http2ClientStream} from HEADERS/CONTINUATION/DATA frames and
 * delivered once the END_STREAM flag has been received.
 * </p>
 * <p>
 * Headers are stored as {@link Http2RequestHeader} because that is the type
 * produced by the shared HPACK decoder (lower-case name bytes and value); the
 * "Request" in the name is historical, the class is really "a decoded header".
 * </p>
 *
 * @author pc
 */
public class Http2ClientResponse {


	public final int streamIdentifier;

	private final List<Http2RequestHeader> headers = new ArrayList<>();

	private LinkedBytes bodyHead, bodyTail;

	private long bodyLength = 0;


	/**
	 * @param streamIdentifier identifier of the stream the response was received
	 *                         on
	 */
	public Http2ClientResponse(int streamIdentifier) {
		super();
		this.streamIdentifier = streamIdentifier;
	}


	/**
	 * Append a decoded header (ENDPOINT OPERATED, called by the stream).
	 *
	 * @param header the header
	 */
	void addHeader(Http2RequestHeader header) {
		headers.add(header);
	}


	/**
	 * Append a body fragment chain (ENDPOINT OPERATED, called by the stream).
	 *
	 * @param fragment the fragment chain
	 */
	void appendBody(LinkedBytes fragment) {
		if(fragment == null) { return; }
		if(bodyHead == null) {
			bodyHead = fragment;
		}
		else {
			bodyTail.next = fragment;
		}
		LinkedBytes tail = fragment;
		bodyLength += tail.length;
		while(tail.next != null) {
			tail = tail.next;
			bodyLength += tail.length;
		}
		bodyTail = tail;
	}


	/**
	 * @return the headers in reception order (pseudo-headers first)
	 */
	public List<Http2RequestHeader> getHeaders() {
		return headers;
	}


	/**
	 * @return the first value of the header with the given name (any case), or
	 *         {@code null}
	 */
	public String getHeaderValue(String name) {
		byte[] nameBytes = name.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.ISO_8859_1);
		for(Http2RequestHeader header : headers) {
			if(header.matchName(nameBytes)) { return header.value; }
		}
		return null;
	}


	/**
	 * @return the {@code :status} pseudo-header as an int, or {@code -1} when
	 *         absent or malformed
	 */
	public int getStatus() {
		String value = getHeaderValue(Http2HeaderField.STATUS.normalizedName);
		if(value == null) { return -1; }
		try { return Integer.parseInt(value.trim()); } catch (NumberFormatException e) { return -1; }
	}


	/**
	 * @return the body chain, or {@code null} when the response had no DATA
	 */
	public LinkedBytes getBody() {
		return bodyHead;
	}


	/**
	 * @return total number of body bytes received
	 */
	public long getBodyLength() {
		return bodyLength;
	}


	/**
	 * @return the body flattened into a byte array (empty array when no body)
	 */
	public byte[] getBodyBytes() {
		byte[] bytes = new byte[(int) bodyLength];
		int index = 0;
		LinkedBytes fragment = bodyHead;
		while(fragment != null) {
			System.arraycopy(fragment.bytes, fragment.offset, bytes, index, fragment.length);
			index += fragment.length;
			fragment = fragment.next;
		}
		return bytes;
	}


	/**
	 * @return the body decoded as UTF-8 text
	 */
	public String getBodyText() {
		return new String(getBodyBytes(), StandardCharsets.UTF_8);
	}


	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder("Http2ClientResponse{ stream-id=" + streamIdentifier + "\n");
		headers.forEach(header -> builder.append("\t").append(header).append("\n"));
		builder.append("\tbody: ").append(bodyLength).append(" bytes\n}");
		return builder.toString();
	}
}
