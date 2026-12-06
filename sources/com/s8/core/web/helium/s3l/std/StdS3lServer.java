package com.s8.core.web.helium.s3l.std;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.s3l.S3lConfiguration;

public class StdS3lServer implements HeEndpoint {

	
	private S3lConfiguration s3lProperties;
	
	private SecretKey initialSecretKey;
	
	private final HeEndpoint rxServer;
	
	private HeEndpointHandler handler;
	
	
	/**
	 * 
	 * @param configuration
	 * @throws HeException
	 */
	public StdS3lServer(HeEndpoint rxServer, HeWebConfiguration configuration) throws HeException {
		super();
		
		this.rxServer = rxServer;
		
		s3lProperties = configuration.s3lLayer;
		
		
		byte[] keyBytes = configuration.s3lLayer.getInitialSecretKey().getBytes(StandardCharsets.US_ASCII);
		try {
			initialSecretKey = CypherUtilities.fromKeyBytes(keyBytes);
		} catch (InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdS3lServer.class, null, "Failed to initialize Standard S3L Server", LOG.format(e));
			throw new HeException("Failed to initialize Standard S3L Server due to: "+e.getMessage());
		}
		
		
		this.rxServer.bindHandler(rxConnection -> {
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
	

	
	public void startS3L() throws Exception {
		// start lower level
				
	}




	@Override
	public void start() throws Exception {
		rxServer.start();
	}



	@Override
	public void stop(SiEventListener onStopped) throws Exception {
		rxServer.stop(onStopped);
	}



	@Override
	public String getName() {
		return rxServer.getName();
	}




}
