package com.s8.core.web.helium.s3l;

import com.s8.core.web.helium.rx.RxConnectionHandler;

/**
 * 
 */
public interface S3lConnection extends RxConnectionHandler {
	
	
	
	
	public void close();

	
	@Override
	public default S3lInbound getRxInboundHandler() { return getS3lInbound(); }	

	public S3lInbound getS3lInbound();
	


	@Override
	public default S3lOutbound getRxOutboundHandler() { return getS3lOutbound(); }

	public S3lOutbound getS3lOutbound();


	/**
	 * send
	 */
	public void send();
	
	
	/**
	 * receive
	 */
	public void receive();
	
}
