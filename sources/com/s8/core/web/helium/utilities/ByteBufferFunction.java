package com.s8.core.web.helium.utilities;

import java.nio.ByteBuffer;


@FunctionalInterface
public interface ByteBufferFunction<R> {

	public R apply(ByteBuffer buffer) throws Exception;
}
