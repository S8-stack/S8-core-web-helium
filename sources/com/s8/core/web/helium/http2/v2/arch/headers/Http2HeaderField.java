package com.s8.core.web.helium.http2.v2.arch.headers;

import static com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing.FULL;
import static com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing.NAME;
import static com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing.NEVER;
import static com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing.NOT;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing;



public class Http2HeaderField {


	/**
	 * <p>
	 * The Accept request HTTP header advertises which content types, expressed as
	 * MIME types, the client is able to understand. Using content negotiation, the
	 * server then selects one of the proposals, uses it and informs the client of
	 * its choice with the Content-Type response header. Browsers set adequate
	 * values for this header depending on the context where the request is done:
	 * when fetching a CSS stylesheet a different value is set for the request than
	 * when fetching an image, video or a script.
	 * </p>
	 * <p>
	 * <b>CORS-safelisted request header</b>: yes, with the additional restriction that
	 * values can't contain a CORS-unsafe request header byte: "():<>?@[\]{},
	 * Delete, Tab and control characters: 0x00 to 0x19.
	 * </p>
	 * ACCEPT(0x12, false, REQUEST, STATIC_OVER_CONNECTION, ),
	 */
	public final static Http2HeaderField ACCEPT = create("Accept", 19, Http2HeaderIndexing.NAME);



	/**
	 * <p>
	 * The Accept-Charset request HTTP header advertises which character encodings
	 * the client understands. Using content negotiation, the server selects one of
	 * the encodings, uses it, and informs the client of its choice within the
	 * Content-Type response header, usually in a charset= parameter. Browsers
	 * usually don't send this header, as the default value for each resource is
	 * usually correct and transmitting it would allow fingerprinting.
	 * </p>
	 * <p>
	 * If the server cannot serve any character encoding from this request header,
	 * it can theoretically send back a 406 Not Acceptable error code. But for a
	 * better user experience, this is rarely done and the Accept-Charset header is
	 * ignored.
	 * </p>
	 */
	//ACCEPT_CHARSET(0x10, false, , , "accept-charset", "Accept-Charset"),
	public final static Http2HeaderField ACCEPT_CHARSET = create("Accept-Charset", 15, Http2HeaderIndexing.NOT);


	/**
	 * <p>
	 * The Accept-Encoding request HTTP header advertises which content encoding,
	 * usually a compression algorithm, the client is able to understand. Using
	 * content negotiation, the server selects one of the proposals, uses it and
	 * informs the client of its choice with the Content-Encoding response header.
	 * </p>
	 * <p>
	 * Even if both the client and the server supports the same compression
	 * algorithms, the server may choose not to compress the body of a response, if
	 * the identity value is also acceptable. Two common cases lead to this:
	 * </p>
	 * <p>
	 * The data to be sent is already compressed and a second compression won't lead
	 * to smaller data to be transmitted. This may be the case with some image
	 * formats; The server is overloaded and cannot afford the computational
	 * overhead induced by the compression requirement. Typically, Microsoft
	 * recommends not to compress if a server uses more than 80% of its
	 * computational power. As long as the identity value, meaning no encoding, is
	 * not explicitly forbidden, by an identity;q=0 or a *;q=0 without another
	 * explicitly set value for identity, the server must never send back a 406 Not
	 * Acceptable error.
	 * </p>
	 * ACCEPT_ENCODING(0x11, false, REQUEST, STATIC_OVER_CONNECTION, ),

	 */
	public final static Http2HeaderField ACCEPT_ENCODING = create("Accept-Encoding", 16, Http2HeaderIndexing.NOT);


	public final static Http2HeaderField ACCEPT_LANGUAGE = create("Accept-Language", 17, Http2HeaderIndexing.NOT);


	public final static Http2HeaderField ACCEPT_RANGES = create("Accept-Ranges", 18, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField ACCESS_CONTROL_ALLOW_HEADERS = create("Access-Control-Allow-Headers", -1, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField ACCESS_CONTROL_ALLOW_METHOD = create("Access-Control-Allow-Method", -1, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField ACCESS_CONTROL_ALLOW_ORIGIN = create("Access-Control-Allow-Origin", 20, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField ACCESS_CONTROL_REQUEST_HEADERS = create("access-control-request-headers", -1, Http2HeaderIndexing.NAME);


	/**
	 * 
	 */
	public final static Http2HeaderField ACCESS_CONTROL_REQUEST_METHOD = create("Access-Control-Request-Method", -1, Http2HeaderIndexing.NAME);


	/**
	 * 
	 */
	public final static Http2HeaderField AGE = create("Age", 21, Http2HeaderIndexing.NOT);

	
	/**
	 * 
	 */
	public final static Http2HeaderField ALLOW = create("Allow", 22, Http2HeaderIndexing.NOT);

	
	/**
	 * 
	 */
	public final static Http2HeaderField AUTHORITY = createPseudo(":authority", 1, Http2HeaderIndexing.FULL);



	public final static Http2HeaderField AUTHORIZATION = create("Authorization", 23, Http2HeaderIndexing.FULL);


	/**
	 * 
	 */
	public final static Http2HeaderField CACHE_CONTROL = create("Cache-control", 24, Http2HeaderIndexing.FULL);



	public final static Http2HeaderField CONNECTION = create("Connection", -1, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField CONTENT_DISPOSITION = create("Content-Disposition", 25, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField CONTENT_ENCODING = create("Content-Encoding", 26, Http2HeaderIndexing.FULL);


	public final static Http2HeaderField CONTENT_LANGUAGE = create("Content-Language", 27, Http2HeaderIndexing.FULL);


	/**
	 * 
	 */
	public final static Http2HeaderField CONTENT_LENGTH = create("Content-Length", 28, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField CONTENT_LOCATION = create("Content-Location", 29, Http2HeaderIndexing.FULL);



	public final static Http2HeaderField CONTENT_RANGE = create("Content-Range", 30,  NOT);


	public final static Http2HeaderField CONTENT_TYPE = create("Content-Type", 31, FULL);


	public final static Http2HeaderField COOKIE = create("Cookie", 32, NEVER);


	public final static Http2HeaderField DATE = create("Date", 33, NAME);



	public final static Http2HeaderField E_TAG = create("ETag", 34, NOT);



	public final static Http2HeaderField EXPECT = create("Expect", 35, NOT);

	
	public final static Http2HeaderField EXPIRES = create("Expires", 36, NOT);


	public final static Http2HeaderField FROM = create("From", 37, NAME);


	public final static Http2HeaderField HOST = create("Host", 38, NAME);


	public final static Http2HeaderField IF_MATCH = create("If-Match", 39, NOT);


	public final static Http2HeaderField IF_MODIFIED_SINCE = create("If-Modified-Since", 40, NOT);


	public final static Http2HeaderField IF_NONE_MATCH = create("If-None-Match", 41, NOT);


	public final static Http2HeaderField IF_RANGE = create("If-Range", 42, NOT);

	public final static Http2HeaderField IF_UNMODIFIED_SINCE = create("If-Unmodified-Since", 43, NOT);


	public final static Http2HeaderField LAST_MODIFIED = create("Last-Modified", 44, NOT);

	
	public final static Http2HeaderField LINK = create("Link", 45, NOT);

	public final static Http2HeaderField LOCATION = create("Location", 46, NOT);


	public final static Http2HeaderField MAX_FORWARDS = create("Max-Forwads", 47, NAME);


	public final static Http2HeaderField METHOD = createPseudo(":method", 2, FULL);


	public final static Http2HeaderField ORIGIN = create("Origin", -1, Http2HeaderIndexing.NAME);


	public final static Http2HeaderField PATH = createPseudo(":path", 4, FULL);


	public final static Http2HeaderField PRAGMA = createPseudo("Pragma", -1, NOT);


	public final static Http2HeaderField PROXY_AUTHENTICATE = create("Proxy-Authenticate", 48, NOT);

	public final static Http2HeaderField PROXY_AUTHORIZATION = create("Proxy-Authorization", 49, NOT);


	public final static Http2HeaderField RANGE = create("Range", 50, NAME);


	public final static Http2HeaderField REFERER = create("Referer", 51, NOT);


	public final static Http2HeaderField REFRESH = create("Refresh", 52, NOT);

	public final static Http2HeaderField RETRY_AFTER = create("Retry-After", 53, NOT);


	public final static Http2HeaderField SCHEME = createPseudo(":scheme", 6, FULL);


	public final static Http2HeaderField SERVER = create("Server", 54, NAME);


	public final static Http2HeaderField SET_COOKIE = create("Set-Cookie", 55, NEVER);

	
	public final static Http2HeaderField STATUS = createPseudo(":status", 8, FULL);


	public final static Http2HeaderField STRICT_TRANSPORT_SECURITY = create("Strict-Transport-Security", 56, NOT);
	

	public final static Http2HeaderField TRANSFER_ENCODING = create("Transfer-Encoding", 57, FULL);


	public final static Http2HeaderField X_NMAPPED = create("X-Unmapped", -1, NOT);


	public final static Http2HeaderField UPGRADE_INSECURE_REQUESTS = create("Upgrade-Insecure-Requests", -1, NOT);


	public final static Http2HeaderField USER_AGENT = create("User-Agent", 58, FULL);


	public final static Http2HeaderField VARY = create("Vary", 59, NOT);


	public final static Http2HeaderField VIA = create("via", 60, NOT);


	public final static Http2HeaderField WWW_AUTHENTICATE = create("WWW-Authenticate", 61, NOT);


	public final static Http2HeaderField X_Special = create("X-Special", -1, NOT);

	
	
	private static Http2HeaderField create(String name, int staticIndex, Http2HeaderIndexing indexing) {
		return new Http2HeaderField(name, false, staticIndex, indexing);
	}
	
	
	private static Http2HeaderField createPseudo(String name, int staticIndex, Http2HeaderIndexing indexing) {
		return new Http2HeaderField(name, true, staticIndex, indexing);
	}


	public final String name;
	
	
	public final String normalizedName;
	
	
	/**
	 * Locale.ROOT, StandardCharsets.ISO_8859_1
	 */
	public final byte[] nameBytes;

	//public final int hash;

	public final boolean isPseudo;

	public final int nameStaticIndex;

	public final Http2HeaderIndexing indexing;



	public Http2HeaderField(String name, boolean isPseudo, int staticIndex, Http2HeaderIndexing indexing) {
		super();
		
		this.name = name;
		
		this.normalizedName = name.toLowerCase(Locale.ROOT);
		
		this.nameBytes = normalizedName.getBytes(StandardCharsets.ISO_8859_1);
		
		//this.hash = Arrays.hashCode(name.to)
		this.isPseudo = isPseudo;
		this.nameStaticIndex = staticIndex;
		this.indexing = indexing;
	}


}
