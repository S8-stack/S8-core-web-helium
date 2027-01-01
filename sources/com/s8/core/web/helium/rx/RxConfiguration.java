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
	
	
	/**
	 * Maximum number of simultaneous connections of a server; connections above the
	 * limit are closed as soon as accepted (0: no limit)
	 */
	public int maxConnections = 4096;


	/**
	 * Maximum number of simultaneous connections of a server for one remote address
	 * (0: no limit). Off by default, because behind a router or a reverse proxy all
	 * the connections come from the same address.
	 */
	public int maxConnectionsPerAddress = 0;


	/**
	 * Close a connection when the peer has not read a single byte of the pending
	 * data for this delay, in milliseconds (0: never)
	 */
	public long writeTimeout = 60000;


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
		this.networkBufferInitialCapacity = capacity;
	}


	@XML_SetElement(name="max-connections")
	public void setMaxConnections(int n) {
		this.maxConnections = n;
	}


	@XML_SetElement(name="max-connections-per-address")
	public void setMaxConnectionsPerAddress(int n) {
		this.maxConnectionsPerAddress = n;
	}


	@XML_SetElement(name="write-timeout")
	public void setWriteTimeout(long delay) {
		this.writeTimeout = delay;
	}
	
	
	@Override
	public RxConfiguration clone() {
		
		RxConfiguration properties = new RxConfiguration();
		
		properties.isServer = isServer;
		properties.backlog = backlog;
		
		properties.socketConfiguration = socketConfiguration.clone();

		properties.isVerbose = isVerbose;
		
		properties.poolCapacity = poolCapacity;
		properties.networkBufferInitialCapacity = networkBufferInitialCapacity;
		properties.maxConnections = maxConnections;
		properties.maxConnectionsPerAddress = maxConnectionsPerAddress;
		properties.writeTimeout = writeTimeout;
		
		return properties;
	}

}
