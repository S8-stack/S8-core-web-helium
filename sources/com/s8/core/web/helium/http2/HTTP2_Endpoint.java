package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.http2.hpack.HPACK_Context;
import com.s8.core.web.helium.ssl.SslEndpoint;

public interface HTTP2_Endpoint extends SslEndpoint {

	@Override
	public HTTP2_WebConfiguration getWebConfiguration();

	
	public HPACK_Context HPACK_getContext();
	
	
}
