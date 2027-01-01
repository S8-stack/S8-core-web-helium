package com.s8.core.web.helium.rx;


/**
 * 
 */
public class RxConnectionConfiguration {

	public RxSocketConfiguration socketConfiguration = new RxSocketConfiguration();
	
	public int initialNetworkBufferCapacity= 16834;
	
	/** see {@link RxConfiguration#writeTimeout} (0: never) */
	public long writeTimeout = 0;
	
	public boolean isVerbose = false;
	
	
	@Override
	public RxConnectionConfiguration clone() {
		RxConnectionConfiguration config = new RxConnectionConfiguration();
		config.socketConfiguration = socketConfiguration;
		config.initialNetworkBufferCapacity = initialNetworkBufferCapacity;
		config.writeTimeout = writeTimeout;
		config.isVerbose = isVerbose;
		return config;
	}
	
}
