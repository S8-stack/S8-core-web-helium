package com.s8.core.web.helium.ssl;

import java.io.IOException;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;

import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnectionHandler;
import com.s8.core.web.helium.rx.RxServer;

public abstract class SSL_Server extends RxServer {

	private final SSLContext sslContext;
	
	
	private SSL_Properties sslProperties;
	
	/**
	 * 
	 * @param configuration
	 * @throws HeException
	 */
	public SSL_Server(HeWebConfiguration configuration) throws HeException {
		super(configuration);
		
		sslProperties = configuration.sslLayer;
		
		try {
			sslContext = SSL_Module.createContext(configuration.sslLayer);
		} catch (KeyManagementException 
				| UnrecoverableKeyException 
				| NoSuchAlgorithmException 
				| CertificateException
				| KeyStoreException 
				| IOException e) {
			e.printStackTrace();
			
			throw new HeException(e);
		}
	}
	

	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	public abstract SSLConnectionHandler createSSLConnectionHandler();
	
	
	

	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	@Override
	public RxConnectionHandler createRxConnectionHandler() {
		
		boolean isVerbose = sslProperties.isVerbose;
		
		SSLEngine engine = SSL_Module.createEngine(sslContext, sslProperties, true, isVerbose);
		SSL_Connection connection = new SSL_Connection(engine, true, isVerbose);
		
		connection.bind(createSSLConnectionHandler());
		
		return connection;
		
	}


}
