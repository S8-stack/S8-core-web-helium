package com.s8.core.web.helium.ssl;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSessionContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

/**
 * Handle SSL stuff
 * 
 * <p>
 * how-to: GENERATE a new keystore with cmd (on terminal):
 * </p>
 * 
 * <ul>
 * <li><b>Generate the server certificate.</b>: Type the keytool command all on
 * one line:
 * <code>pc$ keytool -genkey -alias server-alias -keyalg RSA -keypass rDfe4_!xef 
 * -storepass rDfe4_!xef -keystore keystore.jks</code></li>
 * 
 * 
 * 
 * When you press Enter, keytool prompts you to enter the server name,
 * organizational unit, organization, locality, state, and country code.
 * 
 * You must type the server name in response to keytool’s first prompt, in which
 * it asks for first and last names. For testing purposes, this can be
 * localhost.
 * 
 * When you run the example applications, the host (server name) specified in
 * the keystore must match the host identified in the javaee.server.name
 * property specified in the file
 * tut-install/examples/bp-project/build.properties.
 * 
 * <p>
 * </p>
 * 
 * @author pc
 *
 *
 */
public class SslModule {

	public static SSLContext createContext(SslConfiguration configuration)
			throws KeyManagementException, NoSuchAlgorithmException, CertificateException, FileNotFoundException,
			IOException, KeyStoreException, UnrecoverableKeyException {
		char[] password = configuration.getKeystorePassword();

		KeyStore keyStore = KeyStore.getInstance("PKCS12");
		try (InputStream is = new BufferedInputStream(new FileInputStream(configuration.getKeystoreFile()))) {
			keyStore.load(is, password);
			is.close();
		} catch (IOException e) {
			System.out.println("[SSL_Module] Failed to load: " + configuration.getKeystoreFile());
			e.printStackTrace();
			LOG.record(EXCEPTION, SslModule.class, null, "SSL_Module", "Failed to load: " + configuration.getKeystoreFile(), LOG.format(e));
		}

		// Create key managers
		KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance("SunX509");
		keyManagerFactory.init(keyStore, password);
		KeyManager[] keyManagers = keyManagerFactory.getKeyManagers();

		// Create trust managers
		TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance("SunX509");
		trustManagerFactory.init(keyStore);
		TrustManager[] trustManagers = trustManagerFactory.getTrustManagers();

		SSLContext sslContext = SSLContext.getInstance(configuration.getEncryptionProtocol());
		sslContext.init(keyManagers, trustManagers, new SecureRandom());

		SSLSessionContext sessionContext = sslContext.getServerSessionContext();
		sessionContext.setSessionTimeout(configuration.getTimeout()); // Set timeout to 30 minutes (1800 seconds)

		return sslContext;
	}

	
	/**
	public static SSLContext createContext(String pathname) throws Exception {

		// retrieve configuration
		Reader reader = new BufferedReader(new InputStreamReader(new FileInputStream(new File(pathname))));
		XML_Codebase context = XML_Codebase.from(SSL_WebConfiguration.class);
		HeWebConfiguration configuration = (SSL_WebConfiguration) context.deserialize(reader);
		reader.close();

		return createContext(configuration.sslLayer);
	}
	*/

	
	/**
	 * Create an SSL engine
	 * @param context
	 * @param config
	 * @param isServerSide
	 * @param isVerbose
	 * @return
	 */
	public static SSLEngine createEngine(SSLContext context, SslConfiguration config, boolean isServerSide,
			boolean isVerbose) {
		/* <init_SSLEngine> */

		// initialize super layer
		int maxPacketSize = config.ssl_maxPacketSize;

		SSLEngine engine = context.createSSLEngine();

		if (isServerSide) {
			/*
			 * Configure the serverEngine to act as a server in the SSL/TLS handshake. Also,
			 * require SSL client authentication.
			 */
			engine.setUseClientMode(false);

			// always require client authentication, as a secured implementation
			// engine.setNeedClientAuth(true);

		} else { // client side
			/*
			 * Similar to above, but using client mode instead.
			 */
			engine.setUseClientMode(true);
		}

		SSLParameters parameters = engine.getSSLParameters();
		if(maxPacketSize > 0) { /* otherwise not set: left to the engine */
			parameters.setMaximumPacketSize(maxPacketSize);
		}
		parameters.setApplicationProtocols(new String[] { "h2", "http/1.1" });

		if (isVerbose) {
			System.out.println("[SSL_Connection] ALPN:");
			for (String p : parameters.getApplicationProtocols()) {
				System.out.println("\t\t-> supported application protocol: " + p);
			}
			LOG.record(DEBUG, SslModule.class, null, "SSL_Connection", "ALPN: supported application protocols: " + String.join(", ", parameters.getApplicationProtocols()));
		}

		engine.setSSLParameters(parameters);

		return engine;
	}

}
