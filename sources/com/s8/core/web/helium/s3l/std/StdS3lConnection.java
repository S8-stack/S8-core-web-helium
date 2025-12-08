package com.s8.core.web.helium.s3l.std;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.NoSuchPaddingException;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxInboundHandler;
import com.s8.core.web.helium.rx.RxOutboundHandler;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.SecretConfiguration;

public class StdS3lConnection implements S3lConnection {


	private final RxConnection rxConnection;
	
	private final SecretConfiguration secretConfiguration;
	
	private final StdS3lInbound inbound;
	
	private final StdS3lOutbound outbound;
	
	
	
	public StdS3lConnection(RxConnection rxConnection, SecretConfiguration secretConfiguration) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {
		super();
		this.rxConnection = rxConnection;
		this.secretConfiguration = secretConfiguration;
		
		this.inbound = new StdS3lInbound(this, rxConnection.getInbound());
		this.outbound = new StdS3lOutbound(rxConnection.getOutbound());
		
		
		byte[] keyBytes = secretConfiguration.getInitialSecretKey().getBytes(StandardCharsets.UTF_8);
		CypherUtilities initialSecret = CypherUtilities.fromKeyBytes(keyBytes);
		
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

}
