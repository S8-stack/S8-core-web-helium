package com.s8.core.web.helium.http2.v2.trash.hpack;

import com.s8.core.web.helium.http2.v1.headers.HTTP2_Header;
import com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderMapping;
import com.s8.core.web.helium.http2.v2.arch.hpack.HPACK_Data;

public class HPACK_Context {
	
	
	
	public final static int STATIC_TABLE_LENGTH = 61;

	public HTTP2_HeaderMapping mapping;

	
	public HPACK_Context(boolean isVerbose) {
		super();
		mapping = new HTTP2_HeaderMapping(isVerbose);
	}
	
	
	
	
	public interface HeadersFragmentHandler {
		public void handle(HPACK_Data data);
	}

	
	
	
	public HTTP2_Header.Prototype getPrototype(String name) {
		return mapping.get(name);
	}
	
	
	
	public HTTP2_Header createHeader(String name) {
		return mapping.get(name).create();
	}
	
	public HTTP2_Header createHeader(String name, String value) {
		return mapping.get(name).parse(value);
	}


}
