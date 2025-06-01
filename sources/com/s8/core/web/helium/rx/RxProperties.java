package com.s8.core.web.helium.rx;

import com.s8.core.io.xml.annotations.XML_SetElement;
import com.s8.core.io.xml.annotations.XML_Type;

@XML_Type(name="RxProperties")
public class RxProperties {

	public boolean isServer = true;

	/**
	 * The backlog parameter is the maximum number of pending connections on the
	 * socket. Its exact semantics are implementation specific. In particular, an
	 * implementation may impose a maximum length or may choose to ignore the
	 * parameter altogther.
	 */
	public int backlog = 50;
	

	/**
	 * <p>
	 * <b>active for server-side</b>
	 * </p>
	 */
	public int port = 1024;
	
	
	
	/**
	 * 
	 */
	public String hostname = "localhost";
	
	
	/**
	 * socket level settings
	 */
	public RxSocketConfiguration socketConfiguration = new RxSocketConfiguration();

	
	public boolean isVerbose;

	
	public int poolCapacity = 1024;
	
	

	/**
	 * Typical required NETWORK_INPUT_STARTING_CAPACITY is 16709. Instead, we add
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int DEFAULT_NETWORK_INPUT_STARTING_CAPACITY = 17408;
	
	/**
	 * <p>
	 * <b>active for server-side</b>
	 * </p>
	 */
	public int networkBufferInitialCapacity = DEFAULT_NETWORK_INPUT_STARTING_CAPACITY;
	
	
	public RxProperties() {
		super();
	}
	

	@XML_SetElement(tag="isServer")
	public void setServerSide(boolean isServer) {
		this.isServer = isServer;
	}


	@XML_SetElement(tag="backlog")
	public void setBacklog(int backlog) {
		this.backlog = backlog;
	}
	

	@XML_SetElement(tag="port")
	public void setPort(int port) {
		this.port = port;
	}

	
	@XML_SetElement(tag="host")
	public void setHostname(String hostname) {
		this.hostname = hostname;
	}

	@XML_SetElement(tag="socket")
	public void setSocketConfiguration(RxSocketConfiguration configuration) {
		this.socketConfiguration = configuration;
	}
	
	
	@XML_SetElement(tag="isVerbose")
	public void setRxVerbose(boolean isVerbose) {
		this.isVerbose = isVerbose;
	}
	
	
	@XML_SetElement(tag="pool-capacity")
	public void setPoolCapacity(int capacity) {
		this.poolCapacity = capacity;
	}
	
	@XML_SetElement(tag="network-buffer-initial-capacity")
	public void setNetworkBufferInitialCapacity(int capacity) {
		this.poolCapacity = capacity;
	}
	
	
	@Override
	public RxProperties clone() {
		
		RxProperties properties = new RxProperties();
		
		properties.isServer = isServer;
		properties.backlog = backlog;
		properties.port = port;
		properties.hostname = hostname;
		
		properties.socketConfiguration = socketConfiguration.clone();

		properties.isVerbose = isVerbose;
		
		properties.poolCapacity = poolCapacity;
		
		return properties;
	}

}
