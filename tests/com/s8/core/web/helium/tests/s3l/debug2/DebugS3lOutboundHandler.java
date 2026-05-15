package com.s8.core.web.helium.tests.s3l.debug2;

import com.s8.core.web.helium.s3l.S3lOutbound;
import com.s8.core.web.helium.s3l.S3lOutboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;

public abstract class DebugS3lOutboundHandler extends S3lOutboundHandler {

	public DebugS3lOutboundHandler(S3lOutbound outbound) {
		super(outbound);
	}

	
	@Override
	public int getRequiredInitialS3lBufferCapacity() {
		return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
	}


	
}
