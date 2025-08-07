package com.s8.core.web.helium.rx;

import com.s8.base.io.xml.annotations.XML_SetElement;
import com.s8.base.io.xml.annotations.XML_Type;

@XML_Type(name="RxProperties")
public class RxConfiguration {

	public boolean isServer = true;

	/**
	 * The backlog parameter is the maximum number of pending connections on the
	 * socket. Its exact semantics are implementation specific. In particular, an
	 * implementation may impose a maximum length or may choose to ignore the
	 * parameter altogther.
	 */
	public int backlog = 50;
	
	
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
	
	
	public RxConfiguration() {
		super();
	}
	

	@XML_SetElement(name="isServer")
	public void setServerSide(boolean isServer) {
		this.isServer = isServer;
	}


	@XML_SetElement(name="backlog")
	public void setBacklog(int backlog) {
		this.backlog = backlog;
	}
	

	@XML_SetElement(name="socket")
	public void setSocketConfiguration(RxSocketConfiguration configuration) {
		this.socketConfiguration = configuration;
	}
	
	
	@XML_SetElement(name="is-verbose")
	public void setRxVerbose(boolean isVerbose) {
		this.isVerbose = isVerbose;
	}
	
	
	@XML_SetElement(name="pool-capacity")
	public void setPoolCapacity(int capacity) {
		this.poolCapacity = capacity;
	}
	
	@XML_SetElement(name="network-buffer-initial-capacity")
	public void setNetworkBufferInitialCapacity(int capacity) {
		this.poolCapacity = capacity;
	}
	
	
	@Override
	public RxConfiguration clone() {
		
		RxConfiguration properties = new RxConfiguration();
		
		properties.isServer = isServer;
		properties.backlog = backlog;
		
		properties.socketConfiguration = socketConfiguration.clone();

		properties.isVerbose = isVerbose;
		
		properties.poolCapacity = poolCapacity;
		
		return properties;
	}

}
