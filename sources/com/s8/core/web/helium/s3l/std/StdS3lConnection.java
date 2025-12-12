package com.s8.core.web.helium.s3l.std;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lConnectionHandler;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.SecretConfiguration;
import com.s8.core.web.helium.s3l.std.in.StdS3lInbound;

public class StdS3lConnection implements S3lConnection {


	private final S3lConnectionHandler handler;
	
	private final RxConnection rxConnection;
	
	private final SecretConfiguration secretConfiguration;
	
	private final StdS3lInbound inbound;
	
	private final StdS3lOutbound outbound;
	
	
	
	public StdS3lConnection(S3lConnectionHandler handler, RxConnection rxConnection, SecretConfiguration secretConfiguration) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {
		super();
		
		this.handler = handler;
		this.rxConnection = rxConnection;
		this.secretConfiguration = secretConfiguration;
		
		byte[] keyBytes = secretConfiguration.getInitialSecretKey().getBytes(StandardCharsets.UTF_8);
		SecretKey initialSecretKey = CypherUtilities.fromKeyBytes(keyBytes);
		
		// StdS3lConnection s3lConnection, RxInbound rxInbound, S3lInboundHandler handler, SecretKey initialKey
		this.inbound = new StdS3lInbound(this, rxConnection.getInbound(), handler.getS3lInboundHandler(), initialSecretKey);
		this.outbound = new StdS3lOutbound(rxConnection.getOutbound());
		
		
		
		secrets = new CircularAutoMap<CypherUtilities>(CypherUtilities.class, 8);
		long keyIndex = secrets.append(initialSecret);
		
		inbound.setSecret(keyIndex, initialSecret);
		outbound.setSecret(keyIndex, initialSecret);
		
	}



	@Override
	public void initialize() {
		// TODO Auto-generated method stub
		
	}



	@Override
	public RxConnection getRxConnection() {
		return rxConnection;
	}



	@Override
	public RxInboundHandler getRxInboundHandler() {
		return inbound;
	}



	@Override
	public RxOutboundHandler getRxOutboundHandler() {
		return outbound;
	}



	@Override
	public void close() {
		rxConnection.rx_initiateClosing();
	}

}
