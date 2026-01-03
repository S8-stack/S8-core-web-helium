package com.s8.core.web.helium.http2.v2.message;

import static com.s8.core.web.helium.http2.v2.message.HTTP2_HeaderRefresh.*;
import static com.s8.core.web.helium.http2.v2.message.HTTP2_HeaderTarget.*;


public class Http2HeaderPresets {

	
	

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
	public final static Http2HeaderField Accept = new Http2HeaderField(
			0x12,
			new String[] { "accept", "Accept"}, 
			false,
			HTTP2_HeaderTarget.REQUEST, 
			HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);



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
	public final static Http2HeaderField AcceptCharset = new Http2HeaderField(
			0x10,
			new String[] { "accept-charset", "Accept-Charset"}, 
			false, 
			HTTP2_HeaderTarget.REQUEST, 
			HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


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
	public final static Http2HeaderField ACCEPT_ENCODING = new Http2HeaderField(
			0x11,
			new String[] { "accept-encoding"}, 
			false, 
			HTTP2_HeaderTarget.REQUEST, HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


	public final static Http2HeaderField AcceptLanguage = new Http2HeaderField(0x13,
			new String[] { "accept-language", "Accept-Language"}, 
			false, 
			HTTP2_HeaderTarget.REQUEST, HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


	public final static Http2HeaderField AcceptRanges = new Http2HeaderField(
			0x14,
			new String[] { "accept-ranges"}, 
			false, 
			HTTP2_HeaderTarget.RESPONSE, HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


	public final static Http2HeaderField AccessControlAllowHeaders = new Http2HeaderField(
			0x15,
			new String[] { "access-control-allow-headers", "Access-Control-Allow-Headers"}, 
			false, 
			HTTP2_HeaderTarget.RESPONSE, HTTP2_HeaderRefresh.FEW_STATES);



	public final static Http2HeaderField AccessControlAllowMethod = new Http2HeaderField(
			0x15,
			new String[] { "access-control-allow-method", "Access-Control-Allow-Method"}, 
			false, 
			HTTP2_HeaderTarget.RESPONSE, HTTP2_HeaderRefresh.FEW_STATES);


	public final static Http2HeaderField AccessControlAllowOrigin = new Http2HeaderField(
			0x15,
			new String[] { "access-control-allow-origin"}, 
			false, HTTP2_HeaderTarget.RESPONSE, HTTP2_HeaderRefresh.FEW_STATES);


	public final static Http2HeaderField AccessControlRequestHeaders = new Http2HeaderField(
			0x15,
			new String[] { "access-control-request-headers"}, 
			false, 
			HTTP2_HeaderTarget.REQUEST, HTTP2_HeaderRefresh.ALWAYS_RENEWED);


	/**
	 * 
	 */
	public final static Http2HeaderField AccessControlRequestMethod = new Http2HeaderField(
			0x15,
			new String[] { "access-control-request-method"}, 
			false, 
			HTTP2_HeaderTarget.REQUEST, HTTP2_HeaderRefresh.ALWAYS_RENEWED);


	/**
	 * 
	 */
	public final static Http2HeaderField Age = new Http2HeaderField(
			0x16,
			new String[] { "age"}, 
			false,
			HTTP2_HeaderTarget.RESPONSE, HTTP2_HeaderRefresh.ALWAYS_RENEWED);

	/**
	 * 
	 */
	public final static Http2HeaderField Allow = new Http2HeaderField(
			0x17,
			new String[] { "allow" }, 
			false,
			HTTP2_HeaderTarget.ENTITY, HTTP2_HeaderRefresh.FEW_STATES);

	/**
	 * 
	 */
	public final static Http2HeaderField Authority = new Http2HeaderField(
			0x18,
			new String[] { ":authority"}, 
			true,
			HTTP2_HeaderTarget.ENTITY, HTTP2_HeaderRefresh.FEW_STATES);



	public final static Http2HeaderField Authorization = new Http2HeaderField(
			0x19,
			new String[] { "authorization"}, 
			false,
			HTTP2_HeaderTarget.REQUEST, HTTP2_HeaderRefresh.ALWAYS_RENEWED);


	/**
	 * 
	 */
	public final static Http2HeaderField CacheControl = new Http2HeaderField(
			0x20,
			new String[] { "cache-control"}, 
			false,
			HTTP2_HeaderTarget.GENERAL, HTTP2_HeaderRefresh.FEW_STATES);



	public final static Http2HeaderField Connection = new Http2HeaderField(
			0x21,
			new String[] { "connection"}, 
			false,
			HTTP2_HeaderTarget.GENERAL, HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


	public final static Http2HeaderField ContentDisposition = new Http2HeaderField(
			0x22,
			new String[] { "content-disposition" }, 
			false,
			HTTP2_HeaderTarget.RESPONSE, 
			HTTP2_HeaderRefresh.ALWAYS_RENEWED);


	public final static Http2HeaderField ContentEncoding = new Http2HeaderField(
			0x23,
			new String[] { "content-encoding"}, 
			false,
			HTTP2_HeaderTarget.RESPONSE, 
			HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


	public final static Http2HeaderField ContentLanguage = new Http2HeaderField(
			0x24,
			new String[] { "content-language"}, 
			false,
			HTTP2_HeaderTarget.ENTITY, 
			HTTP2_HeaderRefresh.STATIC_OVER_CONNECTION);


	/**
	 * 
	 */
	public final static Http2HeaderField ContentLength = new Http2HeaderField(
			0x25,
			new String[] { "content-length"}, 
			false,
			HTTP2_HeaderTarget.ENTITY, 
			HTTP2_HeaderRefresh.ALWAYS_RENEWED);


	public final static Http2HeaderField ContentLocation = new Http2HeaderField(
			0x26,
			new String[] { "content-location"}, 
			false,
			HTTP2_HeaderTarget.ENTITY, 
			HTTP2_HeaderRefresh.ALWAYS_RENEWED);



	public final static Http2HeaderField ContentRange = new Http2HeaderField(
			0x27,
			new String[] { "content-range"}, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField ContentType = new Http2HeaderField(
			0x28,
			new String[] { "content-type"}, 
			false,
			ENTITY, 
			FEW_STATES);


	public final static Http2HeaderField Cookie = new Http2HeaderField(
			0x29,
			new String[] { "cookie"}, 
			false,
			REQUEST, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField Date = new Http2HeaderField(
			0x30,
			new String[] { "date"}, 
			false,
			GENERAL, 
			ALWAYS_RENEWED);



	public final static Http2HeaderField ETag = new Http2HeaderField(
			0x31,
			new String[] { "etag"}, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);



	public final static Http2HeaderField Expect = new Http2HeaderField(0x32, new String[] { "expect" }, 
			false,
			REQUEST, ALWAYS_RENEWED);

	public final static Http2HeaderField Expires = new Http2HeaderField(0x33, new String[] { "expires" }, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField From = new Http2HeaderField(0x34, new String[] { "from"}, false,
			REQUEST, STATIC_OVER_CONNECTION);


	public final static Http2HeaderField Host = new Http2HeaderField(0x35, new String[] { "host"}, false,
			REQUEST, STATIC_OVER_CONNECTION);


	public final static Http2HeaderField IfMatch = new Http2HeaderField(0x36, new String[] { "if-match" }, false,
			REQUEST, ALWAYS_RENEWED);


	public final static Http2HeaderField IfModifiedSince = new Http2HeaderField(0x37, new String[] { "if-modified-since"}, false,
			REQUEST, ALWAYS_RENEWED);


	public final static Http2HeaderField IfNoneMatch = new Http2HeaderField(
			0x38,
			new String[] { "if-none-match" }, 
			false,
			REQUEST, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField IfRange = new Http2HeaderField(
			0x39,
			new String[] { "if-range"}, 
			false,
			REQUEST, 
			ALWAYS_RENEWED);

	public final static Http2HeaderField IfUnmodifiedSince = new Http2HeaderField(
			0x40,
			new String[] { "if-unmodified-since"}, 
			false,
			REQUEST, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField LastModified = new Http2HeaderField(
			0x41,
			new String[] { "last-modified"}, 
			false,
			REQUEST, 
			ALWAYS_RENEWED);

	public final static Http2HeaderField Link = new Http2HeaderField(
			0x42,
			new String[] { "link" }, 
			false,
			RESPONSE, 
			STATIC_OVER_CONNECTION);

	public final static Http2HeaderField Location = new Http2HeaderField(
			0x43,
			new String[] { "location" }, 
			false,
			RESPONSE, 
			STATIC_OVER_CONNECTION);


	public final static Http2HeaderField MaxForwards = new Http2HeaderField(
			0x44,
			new String[] { "max-forwads" }, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField Method = new Http2HeaderField(
			0x45,
			new String[] { ":method"}, 
			true,
			REQUEST, 
			FEW_STATES);


	public final static Http2HeaderField Origin = new Http2HeaderField(
			0x15,
			new String[] { "origin", "Origin", "ORIGIN" }, 
			false, 
			HTTP2_HeaderTarget.REQUEST, 
			HTTP2_HeaderRefresh.ALWAYS_RENEWED);


	public final static Http2HeaderField Path = new Http2HeaderField(
			0x46,
			new String[] { ":path"}, 
			true,
			REQUEST, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField Pragma = new Http2HeaderField(
			0xa1,
			new String[] { "pragma", "Pragma", "PRAGMA" }, 
			false,
			GENERAL, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField ProxyAuthenticate = new Http2HeaderField(
			0x47,
			new String[] { "proxy-authenticate" }, 
			false,
			RESPONSE, 
			FEW_STATES);

	public final static Http2HeaderField ProxyAuthorization = new Http2HeaderField(
			0x48,
			new String[] { "proxy-authorization" }, 
			false,
			RESPONSE, 
			FEW_STATES);


	public final static Http2HeaderField Range = new Http2HeaderField(
			0x50,
			new String[] { "range" }, 
			false,
			RESPONSE, ALWAYS_RENEWED);


	public final static Http2HeaderField Referer = new Http2HeaderField(
			0x51,
			new String[] { "referer" }, 
			false,
			REQUEST, ALWAYS_RENEWED);


	public final static Http2HeaderField Refresh = new Http2HeaderField(
			0x52,
			new String[] { "refresh" }, 
			false,
			REQUEST, 
			ALWAYS_RENEWED);

	public final static Http2HeaderField RetryAfter = new Http2HeaderField(
			0x53,
			new String[] { "retry-after" }, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField Scheme = new Http2HeaderField(
			0x54,
			new String[] { ":scheme"}, 
			true,
			GENERAL, 
			FEW_STATES);


	public final static Http2HeaderField Server = new Http2HeaderField(
			0x55,
			new String[] { "server" }, 
			false,
			RESPONSE, 
			FEW_STATES);


	public final static Http2HeaderField SetCookie = new Http2HeaderField(
			0x56,
			new String[] { "set-cookie" }, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);

	public final static Http2HeaderField Status = new Http2HeaderField(
			0x60,
			new String[] { ":status"}, 
			true,
			RESPONSE, 
			FEW_STATES);


	public final static Http2HeaderField StrictTransportSecurity = new Http2HeaderField(
			0x61,
			new String[] { "strict-transport-security" }, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField Unmapped = new Http2HeaderField(
			0xf0,
			new String[] { "x-unmapped", "X-Unmapped" }, 
			false,
			GENERAL, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField UpgradeInsecureRequest = new Http2HeaderField(
			0xa0,
			new String[] { "upgrade-insecure-requests", "Upgrade-Insecure-Requests" }, 
			false,
			REQUEST, 
			FEW_STATES);


	public final static Http2HeaderField UserAgent = new Http2HeaderField(
			0x63,
			new String[] { "user-agent"}, 
			false,
			REQUEST, 
			STATIC_OVER_CONNECTION);


	public final static Http2HeaderField Vary = new Http2HeaderField(0x64, new String[] { "vary", "Vary", "VARY" }, false,
			RESPONSE, 
			ALWAYS_RENEWED);


	public final static Http2HeaderField Via = new Http2HeaderField(0x65, new String[] { "via" }, true,
			GENERAL, ALWAYS_RENEWED);


	public final static Http2HeaderField WWW_Authenticate = new Http2HeaderField(0x66, new String[] { "www-authenticate"},  false,
			RESPONSE, FEW_STATES);


	public final static Http2HeaderField XSpecial = new Http2HeaderField(0x80, new String[] { "x-special"}, false,
			HTTP2_HeaderTarget.ENTITY, ALWAYS_RENEWED);
	
	
	
	
	public final static Http2HeaderField[] FIELDS = new Http2HeaderField[] {

			/**
			 * From Chrome debug: " "error":"Pseudo header must not follow regular headers.","header_name":":status""
			 */
			/* <pseudo-headers> */
			Http2HeaderPresets.Authority, 
			Http2HeaderPresets.Method, 
			Http2HeaderPresets.Path,
			Http2HeaderPresets.Scheme,
			Http2HeaderPresets.Status,
			/* </pseudo-headers> */

			Http2HeaderPresets.AcceptCharset,
			Http2HeaderPresets.Accept,
			Http2HeaderPresets.AcceptCharset,
			Http2HeaderPresets.ACCEPT_ENCODING,
			Http2HeaderPresets.AcceptLanguage,
			Http2HeaderPresets.AcceptRanges,
			Http2HeaderPresets.AccessControlAllowOrigin,
			Http2HeaderPresets.Age,
			Http2HeaderPresets.Allow,

			Http2HeaderPresets.Authorization,
			Http2HeaderPresets.CacheControl,
			Http2HeaderPresets.Connection,
			ContentDisposition,
			ContentEncoding,
			ContentLanguage,
			ContentLength,
			ContentLocation,
			ContentRange,
			ContentType,
			Cookie,
			Date,
			ETag,
			Expect,
			Expires,
			From,
			Host,

			IfMatch,
			IfModifiedSince,
			IfNoneMatch,
			IfRange,
			IfUnmodifiedSince,
			LastModified,
			Link,
			Location,
			MaxForwards,


			Pragma,
			ProxyAuthenticate,
			ProxyAuthorization,
			Range,
			Referer,
			Refresh,
			RetryAfter,

			Server,
			SetCookie,
			StrictTransportSecurity,
			Unmapped,
			UpgradeInsecureRequest,
			UserAgent,
			Vary,
			Via,
			WWW_Authenticate,
			XSpecial
	};
}
