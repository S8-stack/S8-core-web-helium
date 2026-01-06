package com.s8.core.web.helium.http2.v2.out.headers;

import com.s8.core.web.helium.http2.v2.messages.Http2Header;

/**
 * 
 * @author pc
 *
 */
public class Http2ResponseHeader implements Http2Header {

	
	public final Http2HeaderField field;
	
	public final String value;
	
	
	
	/**
	 * 
	 * @param name
	 * @param value
	 */
	public Http2ResponseHeader(Http2HeaderField field, String value) {
		super();
		this.field = field;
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
		return field.name;
	}

	
	/**
	 * 
	 * @return
	 */
	@Override
	public String getValue() {
		return value;
	}
	

	/**
	 * 
	 * @return
	 */
	public String getReading() {
		return field.name + "=" + value;
	}

	
	
	
	
	@Override
	public int getSize() {
		return getName().length() + value.length() + 32;
	}
	
	
	
	/**
	 * 
	 * @param value
	 * @return
	 */
	public Http2ResponseHeader createFromTemplate(String value) {
		return new Http2ResponseHeader(field, value);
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
