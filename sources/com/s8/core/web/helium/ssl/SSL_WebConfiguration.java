package com.s8.core.web.helium.ssl;

import com.s8.core.io.xml.annotations.XML_SetElement;
import com.s8.core.io.xml.annotations.XML_Type;
import com.s8.core.web.helium.HeWebConfiguration;

@XML_Type(root = true, name="SSL_WebConfiguration", sub= {})
public class SSL_WebConfiguration extends HeWebConfiguration {

	public SslProperties sslLayer;


	
	@XML_SetElement(tag="ssl")
	public void setSslLayerConfiguration(SslProperties layerConfiguration) {
		this.sslLayer = layerConfiguration;
	}

	
	
}
