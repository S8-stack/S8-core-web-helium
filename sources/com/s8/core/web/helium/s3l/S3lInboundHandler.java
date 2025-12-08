package com.s8.core.web.helium.s3l;

import java.io.IOException;

public interface S3lInboundHandler {
	
	
	
	public int getRequiredInitialS3lBufferCapacity();
	
	

	/**
	 * 
	 * @param nBytes
	 * @throws IOException
	 */
	public void onReceived() throws IOException;

}
