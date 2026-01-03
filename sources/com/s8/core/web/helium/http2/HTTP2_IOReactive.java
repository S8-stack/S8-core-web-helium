package com.s8.core.web.helium.http2;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v1.HTTP2_Error;

/**
 * Inspired by <code>QxIOReactive</code>
 * @author pc
 *
 */
public interface HTTP2_IOReactive {

	public HTTP2_Error reactOn(ByteBuffer buffer);
	
}
