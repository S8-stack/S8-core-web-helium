package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.s3l.S3lConfiguration;
import com.s8.core.web.helium.s3l.S3lConnection;


/**
 * 
 */
public abstract class StdS3lClient implements HeClient {
	

	private final HeClient rxClient;
	
	private S3lConfiguration s3lProperties;
	
	private SecretKey initialSecretKey;
	
	private HeEndpointHandler handler;
	
	/**
	 * 
	 * @param configuration
	 * @throws HeException
	 */
	public StdS3lClient(HeClient rxClient, HeWebConfiguration configuration) throws HeException {
		super();
		
		this.rxClient = rxClient;
		
		s3lProperties = configuration.s3lLayer;
		
		
		byte[] keyBytes = configuration.s3lLayer.getInitialSecretKey().getBytes(StandardCharsets.US_ASCII);
		try {
			initialSecretKey = CypherUtilities.fromKeyBytes(keyBytes);
		} catch (InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			throw new HeException("Failed to initialize Standard S3L Server due to: "+e.getMessage());
		}
		
	
		
		rxClient.bindHandler(rxConnection -> {
			StdS3lConnection s3lConnection = new StdS3lConnection(rxConnection);
			s3lConnection.setHandler(handler.createConnectionHandler(s3lConnection));
			s3lConnection.initialize(initialSecretKey);
			return s3lConnection;
		});
	}
	
	
	/**
	 * 
	 */
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}
	
	
	public S3lConfiguration getConfiguration() {
		return s3lProperties;
	}
	
	
	

	@Override
	public void start() throws Exception {
		rxClient.start();
		startS3l();
	}
	
	
	public void startS3l() throws Exception {
		// start lower level
				
	}
	

	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	public abstract HeConnectionHandler createS3lHandler(S3lConnection connection);
	
	

	

	
}
