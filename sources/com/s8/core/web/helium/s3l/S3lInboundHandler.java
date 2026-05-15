package com.s8.core.web.helium.s3l;

import java.io.IOException;
import java.nio.ByteBuffer;

public abstract class S3lInboundHandler {
	
	
	public final S3lInbound s3lInbound;
	
	
	public S3lInboundHandler(S3lInbound s3lInbound) {
		super();
		this.s3lInbound = s3lInbound;
	}



	public abstract int getRequiredInitialS3lBufferCapacity();
	
	

	/**
	 * 
	 * @param nBytes
	 * @throws IOException
	 */
	public abstract void onReceived(ByteBuffer buffer) throws IOException;




}
