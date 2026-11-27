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

import com.s8.core.arch.silicon.Event;
import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.ssl.std.StdSslConnection;

public class SslClient implements SslEndpoint, HeClient {
	
	
	private final HeClient rxClient;
	
	private SSLContext ssl_context;
	
	private SslConfiguration sslProperties;
	
	private HeEndpointHandler handler;

	public SslClient(HeClient client, HeWebConfiguration configuration) throws 
			KeyManagementException, 
			UnrecoverableKeyException, 
			NoSuchAlgorithmException, 
			CertificateException, 
			FileNotFoundException, 
			KeyStoreException, 
			IOException {
		super();
		
		this.rxClient = client;
		this.rxClient.bindHandler(new HeEndpointHandler() {
			
			@Override
			public HeConnectionHandler createConnectionHandler(HeConnection connection) throws HeException {
				boolean isVerbose = sslProperties.isVerbose;
				
				SSLEngine engine = SslModule.createEngine(ssl_context, sslProperties, false, isVerbose);
				StdSslConnection sslConnection = new StdSslConnection(connection, engine, false, isVerbose);
				
				sslConnection.bind(handler.createConnectionHandler(connection));
				
				return sslConnection;
			}
		});
		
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
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}
	
	

	@Override
	public void start() throws Exception {
	
		
		startSSL();
		
		rxClient.start();
		
	}
	
	
	public void startSSL() throws Exception {
		// start lower level
				
	}
	
	@Override
	public SSLContext getSSLContext() {
		return ssl_context;
	}

	@Override
	public void stop(Event stopping) throws Exception {
		rxClient.stop(stopping);
	}

	@Override
	public void send() {
		rxClient.send();
	}

	@Override
	public void receive() {
		rxClient.receive();
	}

	@Override
	public String getName() {
		return rxClient.getName();
	}


}
