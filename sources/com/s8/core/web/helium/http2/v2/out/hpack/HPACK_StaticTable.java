package com.s8.core.web.helium.http2.v2.out.hpack;

import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ACCEPT;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ACCEPT_CHARSET;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ACCEPT_ENCODING;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ACCEPT_LANGUAGE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ACCEPT_RANGES;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ACCESS_CONTROL_ALLOW_ORIGIN;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.AGE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.ALLOW;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.AUTHORITY;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.AUTHORIZATION;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CACHE_CONTROL;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_DISPOSITION;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_ENCODING;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_LANGUAGE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_LENGTH;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_LOCATION;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_RANGE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.CONTENT_TYPE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.COOKIE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.DATE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.EXPECT;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.EXPIRES;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.E_TAG;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.FROM;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.HOST;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.IF_MATCH;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.IF_MODIFIED_SINCE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.IF_NONE_MATCH;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.IF_RANGE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.IF_UNMODIFIED_SINCE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.LAST_MODIFIED;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.LINK;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.LOCATION;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.MAX_FORWARDS;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.METHOD;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.PATH;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.PROXY_AUTHENTICATE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.PROXY_AUTHORIZATION;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.RANGE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.REFERER;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.REFRESH;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.RETRY_AFTER;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.SCHEME;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.SERVER;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.SET_COOKIE;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.STATUS;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.STRICT_TRANSPORT_SECURITY;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.TRANSFER_ENCODING;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.USER_AGENT;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.VARY;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.VIA;
import static com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField.WWW_AUTHENTICATE;

import java.util.List;

import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.out.response.Http2ResponseHeader;

/**
 * 
 * @author pc
 *
 */
public class HPACK_StaticTable {
	
	
	public final static HPACK_StaticTable TABLE = new HPACK_StaticTable();
	

	

	
	public static final int OFFSET = 62;
	
	
	/**
	 * Immutable list
	 */
	public final List<Http2ResponseHeader> entries;
	
	
	/**
	 * 
	 * @param mapping
	 */
	private HPACK_StaticTable() {
		super();
		
		// build headers
		/* build an immutable list */
		entries = List.of(buildEntries());
	}
	
	
	
	
	private static Http2ResponseHeader header(Http2HeaderField field) { return new Http2ResponseHeader(field, null); }
	
	private static Http2ResponseHeader header(Http2HeaderField field, String value) { return new Http2ResponseHeader(field, value); }
	
	
	/**
	 * Static table for HPACK header, as defined in RFC 7541, Appendix A. Static Table Definition
	 */
	private static Http2ResponseHeader[] buildEntries() {
		
		return new Http2ResponseHeader[] {
				/* 01 */ header(AUTHORITY), 
				/* 02 */ header(METHOD, "GET"),
				/* 03 */ header(METHOD, "POST"),
				/* 04 */ header(PATH, "/"),
				/* 05 */ header(PATH, "/index.html"),
				/* 06 */ header(SCHEME, "HTTP"),
				/* 07 */ header(SCHEME, "HTTPS"),
				/* 08 */ header(STATUS, "200"),
				/* 09 */ header(STATUS, "204"),
				/* 10 */ header(STATUS, "206"),
				/* 11 */ header(STATUS, "304"),
				/* 12 */ header(STATUS, "400"),
				/* 13 */ header(STATUS, "404"),
				/* 14 */ header(STATUS, "500"),
				/* 15 */ header(ACCEPT_CHARSET),
				/* 16 */ header(ACCEPT_ENCODING),
				/* 17 */ header(ACCEPT_LANGUAGE),
				/* 18 */ header(ACCEPT_RANGES),
				/* 19 */ header(ACCEPT),
				/* 20 */ header(ACCESS_CONTROL_ALLOW_ORIGIN),
				/* 21 */ header(AGE),
				/* 22 */ header(ALLOW),
				/* 23 */ header(AUTHORIZATION),
				/* 24 */ header(CACHE_CONTROL),
				/* 25 */ header(CONTENT_DISPOSITION),
				/* 26 */ header(CONTENT_ENCODING),
				/* 27 */ header(CONTENT_LANGUAGE),
				/* 28 */ header(CONTENT_LENGTH),
				/* 29 */ header(CONTENT_LOCATION),
				/* 30 */ header(CONTENT_RANGE),
				/* 31 */ header(CONTENT_TYPE),
				/* 32 */ header(COOKIE),
				/* 33 */ header(DATE),
				/* 34 */ header(E_TAG),
				/* 35 */ header(EXPECT),
				/* 36 */ header(EXPIRES),
				/* 37 */ header(FROM),
				/* 38 */ header(HOST),
				/* 39 */ header(IF_MATCH),
				/* 40 */ header(IF_MODIFIED_SINCE),
				/* 41 */ header(IF_NONE_MATCH),
				/* 42 */ header(IF_RANGE),
				/* 43 */ header(IF_UNMODIFIED_SINCE),
				/* 44 */ header(LAST_MODIFIED),
				/* 45 */ header(LINK),
				/* 46 */ header(LOCATION),
				/* 47 */ header(MAX_FORWARDS),
				/* 48 */ header(PROXY_AUTHENTICATE),
				/* 49 */ header(PROXY_AUTHORIZATION),
				/* 50 */ header(RANGE),
				/* 51 */ header(REFERER),
				/* 52 */ header(REFRESH),
				/* 53 */ header(RETRY_AFTER),
				/* 54 */ header(SERVER),
				/* 55 */ header(SET_COOKIE),
				/* 56 */ header(STRICT_TRANSPORT_SECURITY),
				/* 57 */ header(TRANSFER_ENCODING),
				/* 58 */ header(USER_AGENT),
				/* 59 */ header(VARY),
				/* 60 */ header(VIA),
				/* 61 */ header(WWW_AUTHENTICATE)
		};
	}

}
