package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.http2.v1.hpack.HPACK_Context;
import com.s8.core.web.helium.ssl.SslEndpoint;

public interface HTTP2_Endpoint extends SslEndpoint {


	
	public HPACK_Context HPACK_getContext();
	
	
}
