package com.s8.core.web.helium.s3l;

import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.utilities.ByteBufferFunction;

/**
 * 
 */
public interface S3lInbound extends RxInboundHandler {


	/**
	 * 
	 * @param consumer
	 * @return
	 */
	public <R, E extends Exception> R accessS3lBuffer(ByteBufferFunction<R, E> func) throws E;

	
	
}
