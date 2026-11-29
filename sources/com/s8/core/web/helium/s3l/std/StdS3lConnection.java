package com.s8.core.web.helium.s3l.std;

import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.std.in.StdS3lInbound;
import com.s8.core.web.helium.s3l.std.out.StdS3lOutbound;


/**
 * 
 */
public class StdS3lConnection extends S3lConnection {


	
	
	private final StdS3lInbound inbound;
	
	private final StdS3lOutbound outbound;
	
	
	public HeConnectionHandler handler;
	
	
	public StdS3lConnection(HeConnection connection) throws HeException {
		super(connection);
		
		
		// StdS3lConnection s3lConnection, RxInbound rxInbound, S3lInboundHandler handler, SecretKey initialKey
		inbound = new StdS3lInbound(this, connection.getInbound());
		outbound = new StdS3lOutbound(this, connection.getOutbound());	
	}
	
	
	void setHandler(HeConnectionHandler handler){
		this.handler = handler;
		inbound.setHandler(handler.getInboundHandler());
		outbound.setHandler(handler.getOutboundHandler());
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
	public HeInboundHandler getInboundHandler() {
		return inbound;
	}



	@Override
	public HeOutboundHandler getOutboundHandler() {
		return outbound;
	}



	@Override
	public void close() {
		handledConnection.close();
	}


	@Override
	public void send() {
		handledConnection.send();
	}


	@Override
	public void receive() {
		handledConnection.receive();
	}


	@Override
	public HeInbound getInbound() {
		return inbound;
	}


	@Override
	public HeOutbound getOutbound() {
		return outbound;
	}


	@Override
	public void onBound() {
		/* do nothing */
	}


	@Override
	public void onRemotelyClosed() {
		handler.onRemotelyClosed();
	}


	@Override
	public void onFailed(Exception exception) {
		handler.onFailed(exception);
	}


}
