package com.s8.core.web.helium.s3l;

import java.nio.ByteBuffer;

public interface S3lOutboundHandler {

	


	public int getRequiredInitialS3lBufferCapacity();

	/**
	 * 
	 * @param buffer the application buffer
	 */
	public abstract void onSending(ByteBuffer buffer);

}
