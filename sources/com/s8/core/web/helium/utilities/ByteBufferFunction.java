package com.s8.core.web.helium.utilities;

import java.nio.ByteBuffer;


@FunctionalInterface
public interface ByteBufferFunction<R, E extends Exception> {

	public R apply(ByteBuffer buffer) throws E;
	
}
