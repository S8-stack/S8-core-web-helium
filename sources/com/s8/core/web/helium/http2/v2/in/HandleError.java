package com.s8.core.web.helium.http2.v2.in;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v1.HTTP2_Error;

class HandleError extends Receive {

	public final HTTP2_Error error;
	
	public HandleError(Http2Inbound inbound, HTTP2_Error error) {
		super(inbound);
		this.error = error;
	}

	@Override
	public Receive read(ByteBuffer buffer) {
		if(error!=HTTP2_Error.NO_ERROR) {
			inbound.connection.close();
		}
		
		/* force stop processing */
		return null;
	}

}
