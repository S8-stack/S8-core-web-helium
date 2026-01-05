package com.s8.core.web.helium.http2.v2.messages;

import java.util.Locale;

/**
 * 
 */
public class Http2HeaderField {

	public final int code;

	
	/**
	 * Normalized name
	 */
	public final String name;
	
	public final String displayName;

	public final boolean isPseudo;

	public final HTTP2_HeaderTarget target;

	public final HTTP2_HeaderRefresh behavior;


	public Http2HeaderField(int code, String name, boolean isPseudo, HTTP2_HeaderTarget target, HTTP2_HeaderRefresh behavior) {
		super();
		this.code = code;
		this.name = name.toLowerCase(Locale.ROOT);
		this.displayName = name;
		this.isPseudo = isPseudo;
		this.target = target;
		this.behavior = behavior;
	}	

	

}
