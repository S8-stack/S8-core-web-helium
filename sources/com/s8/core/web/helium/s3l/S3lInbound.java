package com.s8.core.web.helium.s3l;

import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.utilities.ByteBufferFunction;

/**
 * 
 */
public abstract class S3lInbound extends RxInboundHandler implements SslInbound {

	

	public S3lInbound(RxInbound rxInbound) {
		super(rxInbound);
	}

	
	/**
	 * 
	 * @param consumer
	 * @return
	 */
	public abstract <R, E extends Exception> R accessS3lBuffer(ByteBufferFunction<R, E> func) throws E;

	
	
}
