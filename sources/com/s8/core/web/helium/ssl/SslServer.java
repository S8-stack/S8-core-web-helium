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
import com.s8.core.web.helium.rx.RxConnectionController;
import com.s8.core.web.helium.rx.RxServer;

public abstract class SslServer extends RxServer implements SslEndpoint {

	private final SSLContext sslContext;
	
	
	private SslConfiguration sslProperties;
	
	/**
	 * 
	 * @param configuration
	 * @throws HeException
	 */
	public SslServer(HeWebConfiguration configuration) throws HeException {
		super(configuration);
		
		sslProperties = configuration.sslLayer;
		
		try {
			sslContext = SslModule.createContext(configuration.sslLayer);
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
	public abstract SslConnectionController createSslController();
	
	
	public void startSSL() throws Exception {
		// start lower level
				
	}

	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	@Override
	public RxConnectionController createRxController() {
		
		boolean isVerbose = sslProperties.isVerbose;
		
		SSLEngine engine = SslModule.createEngine(sslContext, sslProperties, true, isVerbose);
		SslConnection connection = new SslConnection(engine, true, isVerbose);
		
		connection.bind(createSslController());
		
		return connection;
		
	}
	

	@Override
	public SSLContext getSSLContext() {
		return sslContext;
	}


}
