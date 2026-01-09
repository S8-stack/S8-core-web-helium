package com.s8.core.web.helium.http2.v2.out.response;

import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;

public class Http2ResponseHeader {

	
	public final Http2HeaderField field;
	
	public final String value;

	
	/**
	 * 
	 * @param field
	 * @param value
	 */
	public Http2ResponseHeader(Http2HeaderField field, String value) {
		super();
		this.field = field;
		this.value = value;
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
		return field.nameBytes.length + (value != null ? value.length() : 0) + 32;
	}




	public String getReading() {
		return field.normalizedName + '=' + value;
	}




	public String getNormalizedName() {
		return field.normalizedName;
	}
	
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append(field.name);
		builder.append(": ");
		builder.append(value);
		return builder.toString();
	}
	
	
	
}
