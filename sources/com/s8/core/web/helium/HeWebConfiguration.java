package com.s8.core.web.helium;

import com.s8.core.io.xml.annotations.XML_SetElement;
import com.s8.core.io.xml.annotations.XML_Type;
import com.s8.core.web.helium.rx.RxProperties;
import com.s8.core.web.helium.ssl.SSL_Properties;

@XML_Type(name="HeWebConfiguration")
public class HeWebConfiguration {

	/**
	 * has a default with appropriate settings
	 */
	public RxProperties rxLayer = new RxProperties();
	
	public SSL_Properties sslLayer = new SSL_Properties();
	
	
	public HeWebConfiguration() {
		super();
	}
	

	@XML_SetElement(tag="rx")
	public void setRxLayer(RxProperties layerConfiguration) {
		this.rxLayer = layerConfiguration;
	}
	
	@XML_SetElement(tag="ssl")
	public void setSSLLayer(SSL_Properties properties) {
		this.sslLayer = properties;
	}
	
	
	@Override
	public HeWebConfiguration clone() {
		HeWebConfiguration configuration = new HeWebConfiguration();
		configuration.rxLayer = rxLayer.clone();
		return configuration;
	}

}
