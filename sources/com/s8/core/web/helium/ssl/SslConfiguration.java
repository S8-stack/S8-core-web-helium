package com.s8.core.web.helium.ssl;

import java.io.File;
import java.nio.file.Path;

import com.s8.base.io.xml.annotations.XML_SetElement;
import com.s8.base.io.xml.annotations.XML_Type;
import com.s8.base.io.xml.codebase.XML_Codebase;
import com.s8.core.web.helium.ssl.std.StdSslConnection;


/**
 * 
 */
@XML_Type(root = true, name="SslProperties", sub= {})
public class SslConfiguration {

	private Path root;
	
	public String name = "unnamed";
	
	public boolean isVerbose = false;

	/** largest record accepted, see {@link StdSslConnection#INBOUND_TARGET_PACKET_SIZE} */
	public int ssl_maxPacketSize = StdSslConnection.INBOUND_TARGET_PACKET_SIZE;

	/** largest record sent, see {@link StdSslConnection#OUTBOUND_TARGET_PACKET_SIZE} */
	public int ssl_outboundPacketSize = StdSslConnection.OUTBOUND_TARGET_PACKET_SIZE;
	
	private String keystorePathname;

	private String keystorePassword;
	
	public String[] applicationProtocols = {"h2", "http/1.1"};

	private String encryptionProtocol = "TLSv1.3";
	
	private long timeout = 1800;

	
	public String getName() {
		return name;
	}
	
	public int getTimeout() {
		return (int) timeout;
	}

	public boolean isVerbose() {
		return isVerbose;
	}
	
	public String getEncryptionProtocol() {
		return encryptionProtocol;
	}
	
	
	public char[] getKeystorePassword() {
		return keystorePassword.toCharArray();
	}
	
	public File getKeystoreFile() {
		if(root!=null) {
			return root.resolve(keystorePathname).toFile();		
		}
		else {
			return new File(keystorePathname);
		}
	}

	
	/**
	 * 
	 * @param root
	 */
	public void setRoot(Path root) {
		this.root = root;
	}

	@XML_SetElement(name="is-verbose")
	public void setSSLVerbose(boolean isVerbose) {
		this.isVerbose = isVerbose;
	}
	
	@XML_SetElement(name="max-packet-size")
	public void SSL_setMaxPacketSize(int size) {
		this.ssl_maxPacketSize = size;
	}
	
	@XML_SetElement(name="outbound-packet-size")
	public void SSL_setOutboundPacketSize(int size) {
		this.ssl_outboundPacketSize = size;
	}
	
	@XML_SetElement(name="keystore-pathname")
	public void setKeystorePathname(String keystorePathname) {
		this.keystorePathname = keystorePathname;
	}

	@XML_SetElement(name="keystore-password")
	public void setKeystorePassword(String keystorePassword) {
		this.keystorePassword = keystorePassword;
	}

	@XML_SetElement(name="encryption-protocol")
	public void setEncryptionProtocol(String encryptionProtocol) {
		this.encryptionProtocol = encryptionProtocol;
	}
	
	@XML_SetElement(name="application-protocols")
	public void setApplicationProtocols(String protocols) {
		this.applicationProtocols = protocols.split("[ ,]*");
	}
	
	@XML_SetElement(name="timeout")
	public void setTimeout(long timeout) {
		this.timeout = timeout;
	}

	@XML_SetElement(name="name")
	public void setName(String name) {
		this.name = name;
	}
	
	public static SslConfiguration load(Path root, String pathname) throws Exception {
		XML_Codebase context = XML_Codebase.from(SslConfiguration.class);
		SslConfiguration configuration = (SslConfiguration) context.deserialize(root.resolve(pathname).toFile());
		configuration.setRoot(root);
		return configuration;
	}
	
	public static SslConfiguration load(String pathname) throws Exception {
		XML_Codebase context = XML_Codebase.from(SslConfiguration.class);
		return (SslConfiguration) context.deserialize(new File(pathname));
	}
	
	
	
	@Override
	public SslConfiguration clone() {
		
		SslConfiguration config = new SslConfiguration();
		
		config.ssl_maxPacketSize = ssl_maxPacketSize;
		config.ssl_outboundPacketSize = ssl_outboundPacketSize;
		config.keystorePassword = keystorePassword;
		config.keystorePathname = keystorePathname;
		
		config.applicationProtocols = cloneStringArray(applicationProtocols);
		config.encryptionProtocol = encryptionProtocol;
		
		config.isVerbose = isVerbose;
		
		return config;
	}
	
	
	/**
	 * 
	 * @param source
	 * @return
	 */
	public static String[] cloneStringArray(String[] source) {
		if(source != null) {
			int n = source.length;
			String[] target = new String[n];
			for(int i = 0; i<n; i++) { target[i] = source[i]; }
			return target;
		}
		else {
			return null;
		}
	}
}
