package com.s8.core.web.helium.s3l;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;

/**
 * 
 */
public abstract class S3lConnection extends RxConnectionHandler {
	
	
	
	
	public S3lConnection(RxConnection rxConnection) {
		super(rxConnection);
	}


	public abstract void close();

	
	@Override
	public S3lInbound getRxInboundHandler() { return getS3lInbound(); }	

	public abstract S3lInbound getS3lInbound();
	


	@Override
	public S3lOutbound getRxOutboundHandler() { return getS3lOutbound(); }

	public abstract S3lOutbound getS3lOutbound();


	/**
	 * send
	 */
	public abstract void send();
	
	
	/**
	 * receive
	 */
	public abstract void receive();
	
}
