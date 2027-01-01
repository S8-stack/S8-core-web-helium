package com.s8.core.web.helium.ssl;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

import java.io.IOException;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;

import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.ssl.std.StdSslConnection;

public class SslServer implements SslEndpoint {

	private final HeEndpoint rxServer;
	
	private final SSLContext sslContext;
	
	private SslConfiguration sslProperties;
	
	private HeEndpointHandler handler;
	
	/**
	 * 
	 * @param configuration
	 * @throws HeException
	 */
	public SslServer(HeEndpoint rxServer, HeWebConfiguration configuration) throws HeException {
		super();
		
		this.rxServer = rxServer;
		
		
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
			LOG.record(EXCEPTION, SslServer.class, null, "SSL_Server", "Failed to initialize SSL context", LOG.format(e));
			
			throw new HeException(e);
		}
		
		this.rxServer.bindHandler(new HeEndpointHandler() {
			
			@Override
			public HeConnectionHandler createConnectionHandler(HeConnection rxConnection) throws HeException {
				boolean isVerbose = sslProperties.isVerbose;
				
				SSLEngine engine = SslModule.createEngine(sslContext, sslProperties, true, isVerbose);
				StdSslConnection connection = new StdSslConnection(rxConnection, engine, true, sslProperties.ssl_outboundPacketSize, isVerbose);
				
				connection.bind(handler.createConnectionHandler(connection));
				
				return connection;
			}
		});
	}
	
	
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}

	

	@Override
	public SSLContext getSSLContext() {
		return sslContext;
	}


	@Override
	public void start() throws Exception {
		rxServer.start();
		startSSL();
	}


		
	
	public void startSSL() throws Exception {
		
		// start lower level
				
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
