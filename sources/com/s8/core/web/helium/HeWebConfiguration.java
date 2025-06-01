package com.s8.core.web.helium;

import com.s8.core.io.xml.annotations.XML_SetElement;
import com.s8.core.io.xml.annotations.XML_Type;
import com.s8.core.web.helium.rx.RxProperties;

@XML_Type(name="HeWebConfiguration")
public class HeWebConfiguration {

	/**
	 * has a default with appropriate settings
	 */
	public RxProperties rxLayer = new RxProperties();
	
	
	public HeWebConfiguration() {
		super();
	}
	

	@XML_SetElement(tag="rx")
	public void setRxLayer(RxProperties layerConfiguration) {
		this.rxLayer = layerConfiguration;
	}
	
	
	@Override
	public HeWebConfiguration clone() {
		HeWebConfiguration configuration = new HeWebConfiguration();
		configuration.rxLayer = rxLayer.clone();
		return configuration;
	}

}
