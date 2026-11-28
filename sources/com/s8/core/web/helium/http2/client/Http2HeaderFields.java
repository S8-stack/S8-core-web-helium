package com.s8.core.web.helium.http2.client;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.out.response.Http2HeaderIndexing;


/**
 * <h1>Http2HeaderFields</h1>
 * <p>
 * Name → {@link Http2HeaderField} resolution. The shared HPACK encoder encodes
 * {@code Http2ResponseHeader}s, which carry a {@link Http2HeaderField}
 * (static-table index and indexing policy). Decoded headers, on the other hand,
 * only carry a lower-case name. When the client re-emits headers it received
 * (the router forwards request headers to the target and response headers back
 * to the source), it needs the field matching a given name.
 * </p>
 * <p>
 * The well-known fields are discovered once by reflection over the public
 * static constants of {@link Http2HeaderField} (no modification of that shared
 * class is required). Unknown names get a synthetic field with no static index
 * and the {@link Http2HeaderIndexing#NOT} policy (literal without indexing),
 * which is always a valid HPACK encoding.
 * </p>
 *
 * @author pc
 */
public class Http2HeaderFields {


	private final static Map<String, Http2HeaderField> FIELDS = new ConcurrentHashMap<>();

	static {
		for(Field field : Http2HeaderField.class.getFields()) {
			int modifiers = field.getModifiers();
			if(Modifier.isStatic(modifiers) && field.getType() == Http2HeaderField.class) {
				try {
					Http2HeaderField headerField = (Http2HeaderField) field.get(null);
					if(headerField != null) {
						/* first declaration wins (e.g. :authority is declared once) */
						FIELDS.putIfAbsent(headerField.normalizedName, headerField);
					}
				}
				catch (IllegalAccessException e) {
					/* public field: cannot happen */
				}
			}
		}
	}


	/**
	 * <p>
	 * Resolve the field of a header name (case-insensitive). Unknown names yield
	 * a synthetic, cached, non-indexed field; pseudo-headers (starting with
	 * {@code ':'}) are flagged as such.
	 * </p>
	 *
	 * @param name the header name
	 * @return the field, never {@code null}
	 */
	public static Http2HeaderField resolve(String name) {
		String normalizedName = name.toLowerCase(Locale.ROOT);
		return FIELDS.computeIfAbsent(normalizedName,
				n -> new Http2HeaderField(n, n.startsWith(":"), -1, Http2HeaderIndexing.NOT));
	}


	/**
	 * Hop-by-hop headers that a proxy must not forward (RFC 7230 §6.1, RFC 7540
	 * §8.1.2.2: connection-specific header fields are forbidden in HTTP/2).
	 *
	 * @param normalizedName lower-case header name
	 * @return true if the header must be dropped when forwarding
	 */
	public static boolean isHopByHop(String normalizedName) {
		switch(normalizedName) {
		case "connection":
		case "keep-alive":
		case "proxy-connection":
		case "transfer-encoding":
		case "upgrade":
		case "te":
			return true;
		default:
			return false;
		}
	}
}
