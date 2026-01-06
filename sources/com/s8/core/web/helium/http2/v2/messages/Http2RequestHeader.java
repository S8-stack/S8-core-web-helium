package com.s8.core.web.helium.http2.v2.messages;

/**
 * 
 * @author pc
 *
 */
public class Http2RequestHeader implements Http2Header {
	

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
	public final String name;
	
	public final String value;
	
	
	
	/**
	 * 
	 * @param name
	 * @param value
	 */
	public Http2RequestHeader(String name, String value) {
		super();
		this.name = name;
		this.value = value;
	}
	

	
	/**
	 * 
	 * @param name
	 * @return true if header name is the same as argument
	 */
	public boolean isValueEqualTo(String value) {
		if(getValue()!=null) {
			return getValue().equals(value);
		}
		else {
			return false;
		}
	}

	
	
	/**
	 * 
	 * @return header name
	 */
	@Override
	public String getName() {
		return name;
	}

	
	
	
	/**
	 * 
	 * @return
	 */
	@Override
	public String getValue() {
		return value;
	}
	
	
	@Override
	public int getSize() {
		return name.length() + value.length() + 32;
	}
	
	
	
	/**
	 * 
	 * @param value
	 * @return
	 */
	public Http2RequestHeader createFromTemplate(String value) {
		return new Http2RequestHeader(name, value);
	}
	
	
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append(name);
		builder.append(": ");
		builder.append(value);
		return builder.toString();
	}
	


}
