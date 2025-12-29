package com.s8.core.web.helium.tests.s3l;

import com.s8.core.web.helium.s3l.S3lInbound;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;


/**
 * 
 */
public abstract class DebugS3lInboundHandler implements S3lInboundHandler {

	
	public final S3lInbound inbound;
	
	public DebugS3lInboundHandler(S3lInbound inbound) {
		super();
		this.inbound = inbound;
	}

	@Override
	public S3lInbound getS3lInbound() {
		return inbound;
	}

	
	@Override
	public int getRequiredInitialS3lBufferCapacity() {
		return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
	}


}
