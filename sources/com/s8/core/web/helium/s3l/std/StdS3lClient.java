package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.s3l.S3lConfiguration;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.ssl.SslConnectionHandler;


/**
 * 
 */
public abstract class StdS3lClient extends StdRxClient {
	

	private S3lConfiguration s3lProperties;
	
	private SecretKey initialSecretKey;
	
	/**
	 * 
	 * @param configuration
	 * @throws HeException
	 */
	public StdS3lClient(HeWebConfiguration configuration) throws HeException {
		super(configuration);
		
		s3lProperties = configuration.s3lLayer;
		
		
		byte[] keyBytes = configuration.s3lLayer.getInitialSecretKey().getBytes(StandardCharsets.US_ASCII);
		try {
			initialSecretKey = CypherUtilities.fromKeyBytes(keyBytes);
		} catch (InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			throw new HeException("Failed to initialize Standard S3L Server due to: "+e.getMessage());
		}
	}
	
	
	
	public S3lConfiguration getConfiguration() {
		return s3lProperties;
	}
	
	
	

	@Override
	public void start() throws Exception {
	
		
		startS3L();
		
		startRxLayer();
		
	}
	
	
	public void start3SL() throws Exception {
		// start lower level
				
	}
	

	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	public abstract SslConnectionHandler createS3lHandler(S3lConnection connection);
	
	
	public void startS3L() throws Exception {
		// start lower level
				
	}

	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws HeException 
	 * @throws IOException
	 */
	@Override
	public RxConnectionHandler createRxController(RxConnection rxConnection) throws HeException {
		
		//boolean isVerbose = s3lProperties.isVerbose;
		
		
		StdS3lConnection connection = new StdS3lConnection(rxConnection);
		connection.setHandler(createS3lHandler(connection));
		connection.initialize(initialSecretKey);
		return connection;
		
	}


	
}
