package com.s8.core.web.helium.s3l;

import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.rx.RxOutboundHandler;
import com.s8.core.web.helium.ssl.SslOutbound;

/**
 * 
 */
public abstract class S3lOutbound extends RxOutboundHandler implements SslOutbound  {

	public S3lOutbound(RxOutbound rxOutbound) {
		super(rxOutbound);
	}
	
	
}
