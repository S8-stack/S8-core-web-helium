package com.s8.core.web.helium.tests.s3l.debug2;

import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lConnectionHandler;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lOutboundHandler;

public class DebugS3lConnectionHandler implements S3lConnectionHandler {
	
	
	public final S3lConnection connection;
	
	public final S3lInboundHandler inbound;
	
	public final S3lOutboundHandler outbound;
	
	
	

	public DebugS3lConnectionHandler(S3lConnection connection, S3lInboundHandler inbound, S3lOutboundHandler outbound) {
		super();
		this.connection = connection;
		this.inbound = inbound;
		this.outbound = outbound;
	}


	@Override
	public S3lConnection getS3lConnection() {
		return connection;
	}

	@Override
	public S3lInboundHandler getS3lInboundHandler() {
		return inbound;
	}

	@Override
	public S3lOutboundHandler getS3lOutboundHandler() {
		return outbound;
	}

	

}
