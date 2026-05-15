package com.s8.core.web.helium.tests.s3l.debug2;

import com.s8.core.web.helium.s3l.S3lInbound;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;


/**
 * 
 */
public abstract class DebugS3lInboundHandler extends S3lInboundHandler {

	
	
	public DebugS3lInboundHandler(S3lInbound inbound) {
		super(inbound);
	}


	
	@Override
	public int getRequiredInitialS3lBufferCapacity() {
		return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
	}


}
