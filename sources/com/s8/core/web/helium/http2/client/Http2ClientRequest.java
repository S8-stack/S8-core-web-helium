package com.s8.core.web.helium.http2.client;

import java.util.ArrayList;
import java.util.List;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.out.response.Http2ResponseHeader;


/**
 * <h1>Http2ClientRequest</h1>
 * <p>
 * Outgoing HTTP/2 message of the client (a request). It is a plain container:
 * an ordered list of headers (pseudo-headers first, as mandated by RFC 7540
 * §8.1.2.1) and an optional body as a {@link LinkedBytes} chain. The message
 * is turned into frames by {@link SendRequestOperation} when the stream sends
 * it.
 * </p>
 * <p>
 * Headers are stored as {@link Http2ResponseHeader} because that is the type
 * consumed by the shared HPACK encoder; the "Response" in the name is
 * historical, the class is really "an header to be encoded".
 * </p>
 *
 * @author pc
 */
public class Http2ClientRequest {


	private final List<Http2ResponseHeader> headers = new ArrayList<>();

	private LinkedBytes body;

	private boolean hasContentLength = false;


	public Http2ClientRequest() {
		super();
	}


	/**
	 * Convenience constructor building the four request pseudo-headers in the
	 * right order.
	 *
	 * @param method    the method (e.g. {@link HTTP2_Method#GET})
	 * @param scheme    {@code "https"} or {@code "http"}
	 * @param authority host[:port] of the target
	 * @param path      the path (and query)
	 */
	public Http2ClientRequest(HTTP2_Method method, String scheme, String authority, String path) {
		super();
		appendHeader(Http2HeaderField.METHOD, method.aliases[0]);
		appendHeader(Http2HeaderField.SCHEME, scheme);
		appendHeader(Http2HeaderField.AUTHORITY, authority);
		appendHeader(Http2HeaderField.PATH, path);
	}


	/**
	 * Append a header (order is preserved on the wire).
	 *
	 * @param field the header field
	 * @param value the value
	 */
	public void appendHeader(Http2HeaderField field, String value) {
		if(field == Http2HeaderField.CONTENT_LENGTH) { hasContentLength = true; }
		headers.add(new Http2ResponseHeader(field, value));
	}


	/**
	 * Append a header by name (resolved through {@link Http2HeaderFields}).
	 *
	 * @param name  the header name (any case)
	 * @param value the value
	 */
	public void appendHeader(String name, String value) {
		appendHeader(Http2HeaderFields.resolve(name), value);
	}


	/**
	 * Set the body. When a body is set and no {@code content-length} header has
	 * been appended, one is appended automatically: the shared server-side
	 * stream relies on it to know when the request is complete.
	 *
	 * @param body the body chain, or {@code null} for no body
	 */
	public void setBody(LinkedBytes body) {
		this.body = body;
		if(body != null && !hasContentLength) {
			appendHeader(Http2HeaderField.CONTENT_LENGTH, Long.toString(body.getBytecount()));
		}
	}


	/**
	 * @return the headers, in emission order
	 */
	public List<Http2ResponseHeader> getHeaders() {
		return headers;
	}


	/**
	 * @return the body chain, or {@code null}
	 */
	public LinkedBytes getBody() {
		return body;
	}


	/**
	 * @return true if the message carries a body (END_STREAM is then set on the
	 *         last DATA frame instead of the HEADERS frame)
	 */
	public boolean hasBody() {
		return body != null;
	}


	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder("Http2ClientRequest{\n");
		headers.forEach(header -> builder.append("\t").append(header).append("\n"));
		builder.append("\tbody: ").append(body != null ? body.getBytecount() + " bytes" : "none").append("\n}");
		return builder.toString();
	}
}
