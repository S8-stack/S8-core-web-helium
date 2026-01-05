package com.s8.core.web.helium.http2.v2.out.response;

/**
 * 
 * @author pc
 *
 */
public class Http2ResponseHeader {

	
	public final Htt name;
	
	public final String value;
	
	
	
	/**
	 * 
	 * @param name
	 * @param value
	 */
	public Http2ResponseHeader(String name, String value) {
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
	public String getName() {
		return name;
	}

	
	
	
	/**
	 * 
	 * @return
	 */
	public String getValue() {
		return value;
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
		return name.length() + value.length() + 32;
	}
	
	
	
	/**
	 * 
	 * @param value
	 * @return
	 */
	public Http2ResponseHeader createFromTemplate(String value) {
		return new Http2ResponseHeader(name, value);
	}
	
	
	
	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append(getName());
		builder.append(": ");
		builder.append(getValue());
		return builder.toString();
	}
	


}
