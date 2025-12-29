package com.s8.core.web.helium.s3l;

import java.io.IOException;
import java.nio.ByteBuffer;

public interface S3lInboundHandler {
	
	
	public S3lInbound getS3lInbound();
	
	public int getRequiredInitialS3lBufferCapacity();
	
	

	/**
	 * 
	 * @param nBytes
	 * @throws IOException
	 */
	public void onReceived(ByteBuffer buffer) throws IOException;




}
