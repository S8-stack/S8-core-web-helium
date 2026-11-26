package com.s8.core.web.helium.ssl;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.ssl.std.StdSslConnection;

public abstract class SslClient extends StdRxClient implements SslEndpoint {
	
	private SSLContext ssl_context;
	

	private SslConfiguration sslProperties;
	

	public SslClient(HeWebConfiguration configuration) throws 
			KeyManagementException, 
			UnrecoverableKeyException, 
			NoSuchAlgorithmException, 
			CertificateException, 
			FileNotFoundException, 
			KeyStoreException, 
			IOException {
		super(configuration);
		
		sslProperties = configuration.sslLayer;
		
		initialize(configuration.sslLayer);
		
	}
	
	private void initialize(SslConfiguration properties) throws 
		KeyManagementException, 
		UnrecoverableKeyException, 
		NoSuchAlgorithmException, 
		CertificateException, 
		FileNotFoundException, 
		KeyStoreException, 
		IOException
	{
		
		ssl_context = SslModule.createContext(properties);
	}
	
	
	

	@Override
	public void start() throws Exception {
	
		
		startSSL();
		
		startRxLayer();
		
	}
	
	
	public void startSSL() throws Exception {
		// start lower level
				
	}
	
	@Override
	public SSLContext getSSLContext() {
		return ssl_context;
	}



	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	@Override
	public HeConnectionHandler createRxController(HeConnection rxConnection) {
		
		boolean isVerbose = sslProperties.isVerbose;
		
		SSLEngine engine = SslModule.createEngine(ssl_context, sslProperties, false, isVerbose);
		StdSslConnection connection = new StdSslConnection(rxConnection, engine, false, isVerbose);
		
		connection.bind(createConnectionHandler(connection));
		
		return connection;
	}
	

	protected abstract HeConnectionHandler createConnectionHandler(SslConnection connection);
	
}
