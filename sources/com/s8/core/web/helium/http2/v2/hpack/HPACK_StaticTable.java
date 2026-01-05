package com.s8.core.web.helium.http2.v2.hpack;

import java.util.List;

import com.s8.core.web.helium.http2.v2.messages.Http2RequestHeader;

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
	private final List<Http2RequestHeader> entries;
	
	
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
	
	
	/**
	 * Being immutable 
	 * @param index index MUST be withing the [1, 61] range (inclusive)
	 * @return
	 */
	public Http2RequestHeader get(int index) {
		return entries.get(index - 1);
	}
	
	
	
	private static Http2RequestHeader header(String name) { return new Http2RequestHeader(name, null); }
	
	private static Http2RequestHeader header(String name, String value) { return new Http2RequestHeader(name, value); }
	
	
	/**
	 * Static table for HPACK header, as defined in RFC 7541, Appendix A. Static Table Definition
	 */
	private static Http2RequestHeader[] buildEntries() {
		
		return new Http2RequestHeader[] {
				/* 01 */ header(":authority"), 
				/* 02 */ header(":method", "GET"),
				/* 03 */ header(":method", "POST"),
				/* 04 */ header(":path", "/"),
				/* 05 */ header(":path", "/index.html"),
				/* 06 */ header(":scheme", "HTTP"),
				/* 07 */ header(":scheme", "HTTPS"),
				/* 08 */ header(":status", "200"),
				/* 09 */ header(":status", "204"),
				/* 10 */ header(":status", "206"),
				/* 11 */ header(":status", "304"),
				/* 12 */ header(":status", "400"),
				/* 13 */ header(":status", "404"),
				/* 14 */ header(":status", "500"),
				/* 15 */ header("accept-charset"),
				/* 16 */ header("accept-encoding"),
				/* 17 */ header("accept-language"),
				/* 18 */ header("accept-ranges"),
				/* 19 */ header("accept"),
				/* 20 */ header("access-control-allow-origin"),
				/* 21 */ header("age"),
				/* 22 */ header("allow"),
				/* 23 */ header("authorization"),
				/* 24 */ header("cache-control"),
				/* 25 */ header("content-disposition"),
				/* 26 */ header("content-encoding"),
				/* 27 */ header("content-language"),
				/* 28 */ header("content-length"),
				/* 29 */ header("content-location"),
				/* 30 */ header("content-range"),
				/* 31 */ header("content-type"),
				/* 32 */ header("cookie"),
				/* 33 */ header("date"),
				/* 34 */ header("etag"),
				/* 35 */ header("expect"),
				/* 36 */ header("expires"),
				/* 37 */ header("from"),
				/* 38 */ header("host"),
				/* 39 */ header("if-match"),
				/* 40 */ header("if-modified-since"),
				/* 41 */ header("if-none-match"),
				/* 42 */ header("if-range"),
				/* 43 */ header("if-unmodified-since"),
				/* 44 */ header("last-modified"),
				/* 45 */ header("link"),
				/* 46 */ header("location"),
				/* 47 */ header("max-forwards"),
				/* 48 */ header("proxy-authenticate"),
				/* 49 */ header("proxy-authorization"),
				/* 50 */ header("range"),
				/* 51 */ header("referer"),
				/* 52 */ header("refresh"),
				/* 53 */ header("retry-after"),
				/* 54 */ header("server"),
				/* 55 */ header("set-cookie"),
				/* 56 */ header("strict-transport-security"),
				/* 57 */ header("transfer-encoding"),
				/* 58 */ header("user-agent"),
				/* 59 */ header("vary"),
				/* 60 */ header("via"),
				/* 61 */ header("www-authenticate")
		};
	}

}
