package com.s8.core.web.helium.http2.v2.message;


/**
 * 
 */
public class Http2HeaderField {

	public final int code;

	public String preferredName;

	public final String[] names;

	public final boolean isPseudo;

	public final HTTP2_HeaderTarget target;

	public final HTTP2_HeaderRefresh behavior;


	public Http2HeaderField(int code, String[] names, boolean isPseudo, HTTP2_HeaderTarget target, HTTP2_HeaderRefresh behavior) {
		super();
		this.code = code;
		this.preferredName = names[0];
		this.names = names;
		this.isPseudo = isPseudo;
		this.target = target;
		this.behavior = behavior;
	}	

	

}
