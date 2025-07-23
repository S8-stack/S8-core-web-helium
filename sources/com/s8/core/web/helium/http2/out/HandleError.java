package com.s8.core.web.helium.http2.out;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_Error;

class HandleError extends ReactiveFunction {

	public final HTTP2_Error error;

	public HandleError(Http2Outbound inbound, HTTP2_Error error) {
		super(inbound, false);
		this.error = error;
	}

	@Override
	public ReactiveFunction apply(ByteBuffer buffer) {
		// if (error != HTTP2_Error.NO_ERROR) { --> not supposed to happen (hard coded as not happening)
		outbound.connection.close();

		/* force stop processing */
		return null;
		// }

	}

}
