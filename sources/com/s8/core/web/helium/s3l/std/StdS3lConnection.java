package com.s8.core.web.helium.s3l.std;

import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lInbound;
import com.s8.core.web.helium.s3l.S3lOutbound;
import com.s8.core.web.helium.s3l.std.in.StdS3lInbound;
import com.s8.core.web.helium.s3l.std.out.StdS3lOutbound;
import com.s8.core.web.helium.ssl.SslConnectionHandler;
import com.s8.core.web.helium.ssl.SslInbound;
import com.s8.core.web.helium.ssl.SslOutbound;


/**
 * 
 */
public class StdS3lConnection extends S3lConnection {


	
	
	private final StdS3lInbound inbound;
	
	private final StdS3lOutbound outbound;
	
	
	
	public StdS3lConnection(RxConnection rxConnection) throws HeException {
		super(rxConnection);
		
		
		// StdS3lConnection s3lConnection, RxInbound rxInbound, S3lInboundHandler handler, SecretKey initialKey
		inbound = new StdS3lInbound(this, rxConnection.getInbound());
		outbound = new StdS3lOutbound(this, rxConnection.getOutbound());	
	}
	
	
	void setHandler(SslConnectionHandler handler){
		inbound.setHandler(handler.getSslInboundHandler());
		outbound.setHandler(handler.getSslOutboundHandler());
	}
	
	
	void initialize(SecretKey initialSecretKey) {
		inbound.initialize(initialSecretKey);
		outbound.initialize(initialSecretKey);
	}



	@Override
	public void initialize() {
		/* not used */
	}




	@Override
	public S3lInbound getS3lInbound() {
		return inbound;
	}



	@Override
	public S3lOutbound getS3lOutbound() {
		return outbound;
	}



	@Override
	public void close() {
		rxConnection.rx_initiateClosing();
	}


	@Override
	public void send() {
		rxConnection.send();
	}


	@Override
	public void receive() {
		rxConnection.receive();
	}


	@Override
	public SslInbound getInbound() {
		return inbound;
	}


	@Override
	public SslOutbound getOutbound() {
		return outbound;
	}


	/**
	 * 
	 */
	@Override
	public void resume() {
		rxConnection.receive();	
		rxConnection.send();
	}



	@Override
	public void ssl_close() {
		rxConnection.rx_initiateClosing();
	}

}
