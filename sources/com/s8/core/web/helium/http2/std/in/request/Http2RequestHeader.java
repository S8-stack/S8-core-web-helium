package com.s8.core.web.helium.http2.std.in.request;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/**
 * 
 * @author pc
 *
 */
public class Http2RequestHeader {
	
	
	public static Http2RequestHeader fromNetwork(byte[] name, String value) {
		
		/**
		 * name of the header field. This name is US_ASCII in lower case.
		 * 
		 * Rational:
		 * 
		 * In HTTP/2, request header names must be transmitted in lowercase. The HTTP/2
		 * specification (originally RFC 7540, now obsoleted and updated by RFC 9113)
		 * explicitly requires this for header field encoding: "Header field names MUST
		 * be converted to lowercase prior to their encoding in HTTP/2. A request or
		 * response containing uppercase header field names MUST be treated as
		 * malformed." This rule applies to both requests and responses. It exists
		 * primarily to improve the efficiency of HPACK header compression (RFC 7541),
		 * which uses a static table with predefined lowercase header names and Huffman
		 * coding optimized for lowercase characters. Key Points
		 * 
		 * Header names remain case-insensitive for semantic comparison (e.g.,
		 * "Content-Type" equals "content-type"). On the wire (during transmission),
		 * they must be lowercase — implementations automatically convert them, and
		 * sending uppercase names results in a protocol error.
		 * 
		 */
		return new Http2RequestHeader(name, value);
	}
	
	public static Http2RequestHeader create(String name, String value) {
		return new Http2RequestHeader(
				name.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.ISO_8859_1),
				value);
	}

	
	/**
	 * Lower case guaranteed
	 */
	public final byte[] nameBytes;
	
	public final String value;
	
	
	
	
	/**
	 * 
	 * @param name
	 * @param value
	 */
	public Http2RequestHeader(byte[] name, String value) {
		super();
		this.nameBytes = name;
		this.value = value;
	}
	
	
	public String getName() {
		return new String(nameBytes, StandardCharsets.ISO_8859_1);
	}
	
	
	/**
	 * 
	 * @param bytes
	 */
	public boolean matchName(byte[] bytes) {
		
		/** accelerated with intrinsic support (vectorized operation) */
		return Arrays.mismatch(this.nameBytes, bytes) == -1;
	}
	

	
	/**
	 * 
	 * @param nameBytes
	 * @return true if header name is the same as argument
	 */
	public boolean isValueEqualTo(String value) {
		if(value != null) {
			return value.equals(this.value);
		}
		else {
			return false;
		}
	}

	
	
	
	/**
	 * RFC 7541 (HPACK)/4.1
	 * <p>
	 * The size of an entry is the sum of its name's length in octets (as 
	 * defined in Section 5.2), its value's length in octets, and 32.
	 * </p>
	 * <p>
	 * The size of an entry is calculated using the length of its name and 
	 * value without any Huffman encoding applied.
	 * </p>
	 * <p>
	 * Note: The additional 32 octets account for an estimated overhead 
	 * associated with an entry.  For example, an entry structure using 
	 * two 64-bit pointers to reference the name and the value of the 
	 * entry and two 64-bit integers for counting the number of 
	 * references to the name and value would have 32 octets of overhead.
	 * </p>
	 * 
	 */
	public int getSize() {
		return nameBytes.length + value.length() + 32;
	}
	
	
	
	/**
	 * 
	 * @param value
	 * @return
	 */
	public Http2RequestHeader createFromTemplate(String value) {
		return new Http2RequestHeader(nameBytes, value);
	}
	
	
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append(getName());
		builder.append(": ");
		builder.append(value);
		return builder.toString();
	}

	public String getReading() {
		return nameBytes + "=" + value;
	}
	


}
