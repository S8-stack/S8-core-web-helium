package com.s8.core.web.helium.s3l;

import java.nio.ByteBuffer;

public abstract class S3lOutboundHandler {

	
	public final S3lOutbound s3lOutbound;
	
	
	


	public S3lOutboundHandler(S3lOutbound s3lOutbound) {
		super();
		this.s3lOutbound = s3lOutbound;
	}

	public abstract int getRequiredInitialS3lBufferCapacity();

	/**
	 * 
	 * @param buffer the application buffer
	 */
	public abstract void onSending(ByteBuffer buffer);

}
