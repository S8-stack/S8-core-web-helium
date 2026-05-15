package com.s8.core.web.helium.tests.s3l.debug2;

import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.in.SslInboundHandler;
import com.s8.core.web.helium.ssl.out.SslOutboundHandler;

public class DebugS3lConnectionHandler implements SslConnectionHandler {
	
	
	public final S3lConnection connection;
	
	public final SslInboundHandler inbound;
	
	public final SslOutboundHandler outbound;
	
	
	

	public DebugS3lConnectionHandler(S3lConnection connection, SslInboundHandler inbound, SslOutboundHandler outbound) {
		super();
		this.connection = connection;
		this.inbound = inbound;
		this.outbound = outbound;
	}



	@Override
	public SslInboundHandler getSslInboundHandler() {
		return inbound;
	}

	@Override
	public SslOutboundHandler getSslOutboundHandler() {
		return outbound;
	}



	@Override
	public void onBound() {
	}



	@Override
	public void initialize() {
	}

	

}
