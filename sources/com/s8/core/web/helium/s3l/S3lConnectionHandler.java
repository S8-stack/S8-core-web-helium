package com.s8.core.web.helium.s3l;

/**
 * 
 */
public interface S3lConnectionHandler {
	
	
	public S3lConnection getS3lConnection();
	
	public S3lInboundHandler getS3lInboundHandler();
	
	public S3lOutboundHandler getS3lOutboundHandler();


}
