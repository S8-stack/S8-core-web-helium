package com.s8.core.web.helium;

import java.io.File;
import java.nio.file.Path;

import com.s8.base.io.xml.annotations.XML_SetElement;
import com.s8.base.io.xml.annotations.XML_Type;
import com.s8.base.io.xml.codebase.XML_Codebase;
import com.s8.core.web.helium.http1.Http1Configuration;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.rx.RxConfiguration;
import com.s8.core.web.helium.s3l.S3lConfiguration;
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

	public S3lConfiguration s3lLayer = new S3lConfiguration();
	
	public Http1Configuration http1Layer = new Http1Configuration();
	
	public Http2Configuration http2Layer = new Http2Configuration();
	
	
	public HeWebConfiguration() {
		super();
	}
	



	@XML_SetElement(name="rx")
	public void setRxLayer(RxConfiguration properties) {
		this.rxLayer = properties;
	}
	
	@XML_SetElement(name="ssl")
	public void setSslLayer(SslConfiguration properties) {
		this.sslLayer = properties;
	}
	
	@XML_SetElement(name="s3l")
	public void setS3lLayer(S3lConfiguration properties) {
		this.s3lLayer = properties;
	}
	
	@XML_SetElement(name="http1")
	public void setHttp1Layer(Http1Configuration properties) {
		this.http1Layer = properties;
	}
	
	@XML_SetElement(name="http2")
	public void setHttp2Layer(Http2Configuration properties) {
		this.http2Layer = properties;
	}
	
	
	@Override
	public HeWebConfiguration clone() {
		HeWebConfiguration configuration = new HeWebConfiguration();

		configuration.name = name;
		configuration.host = host;
		configuration.port = port;
		
		configuration.rxLayer = rxLayer != null ? rxLayer.clone() : null;
		configuration.sslLayer = sslLayer != null ? sslLayer.clone() : null;
		configuration.http2Layer = http2Layer != null ? http2Layer.clone() : null;
		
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
	
	

	@XML_SetElement(name="name")
	public void setName(String name) {
		this.name = name;
	}

	
	@XML_SetElement(name="host")
	public void setHost(String host) {
		this.host = host;
	}


	@XML_SetElement(name="port")
	public void setPort(int port) {
		this.port = port;
	}






	public static HeWebConfiguration createDefault() {
		return new HeWebConfiguration();
	}




	
}
