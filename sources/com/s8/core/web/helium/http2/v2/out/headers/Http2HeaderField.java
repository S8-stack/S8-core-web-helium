package com.s8.core.web.helium.http2.v2.out.headers;

import java.util.Locale;

import com.s8.core.web.helium.http2.v2.messages.Http2HeaderIndexing;
import com.s8.core.web.helium.http2.v2.messages.HttpHeaderTarget;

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

	public final HttpHeaderTarget target;

	public final Http2HeaderIndexing behavior;


	public Http2HeaderField(int code, String name, boolean isPseudo, HttpHeaderTarget target, Http2HeaderIndexing behavior) {
		super();
		this.code = code;
		this.name = name.toLowerCase(Locale.ROOT);
		this.displayName = name;
		this.isPseudo = isPseudo;
		this.target = target;
		this.behavior = behavior;
	}	

	

}
