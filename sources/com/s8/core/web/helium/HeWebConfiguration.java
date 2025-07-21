package com.s8.core.web.helium;

import java.io.File;
import java.nio.file.Path;

import com.s8.core.io.xml.annotations.XML_SetElement;
import com.s8.core.io.xml.annotations.XML_Type;
import com.s8.core.io.xml.codebase.XML_Codebase;
import com.s8.core.web.helium.rx.RxConfiguration;
import com.s8.core.web.helium.ssl.SslConfiguration;

@XML_Type(name="HeWebConfiguration", root = true)
public class HeWebConfiguration {

	
	/**
	 * endpoint name
	 */
	public String name = "endpoint";


	
	/**
	 * host name
	 */
	public String host = "localhost";
	
	
	/**
	 * <p>
	 * <b>active for server-side</b>
	 * </p>
	 */
	public int port = 1024;
	

	
	
	/**
	 * has a default with appropriate settings
	 */
	public RxConfiguration rxLayer = new RxConfiguration();
	
	public SslConfiguration sslLayer = new SslConfiguration();
	
	
	public HeWebConfiguration() {
		super();
	}
	


	
	

	@XML_SetElement(tag="rx")
	public void setRxLayer(RxConfiguration layerConfiguration) {
		this.rxLayer = layerConfiguration;
	}
	
	@XML_SetElement(tag="ssl")
	public void setSSLLayer(SslConfiguration properties) {
		this.sslLayer = properties;
	}
	
	
	@Override
	public HeWebConfiguration clone() {
		HeWebConfiguration configuration = new HeWebConfiguration();

		configuration.name = name;
		configuration.host = host;
		configuration.port = port;
		
		configuration.rxLayer = rxLayer != null ? rxLayer.clone() : null;
		configuration.sslLayer = sslLayer != null ? sslLayer.clone() : null;
		
		return configuration;
	}
	
	
	private void setRoot(Path root) {
		if(sslLayer != null) { sslLayer.setRoot(root); }
	}

	public static HeWebConfiguration loadConfig(File file) throws Exception {
		XML_Codebase context = XML_Codebase.from(HeWebConfiguration.class);
		return (HeWebConfiguration) context.deserialize(file);
	}
	
	
	public static HeWebConfiguration loadConfig(String pathname) throws Exception {
		return loadConfig(new File(pathname));
	}
	

	public static HeWebConfiguration load(Path root, String pathname) throws Exception {
		HeWebConfiguration configuration = loadConfig(root.resolve(pathname).toFile());
		configuration.setRoot(root);
		return configuration;
	}
	
	

	@XML_SetElement(tag="name")
	public void setName(String name) {
		this.name = name;
	}

	
	@XML_SetElement(tag="host")
	public void setHost(String host) {
		this.host = host;
	}


	@XML_SetElement(tag="port")
	public void setPort(int port) {
		this.port = port;
	}


	
}
