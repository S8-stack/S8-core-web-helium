package com.s8.stack.arch.tests.web.rx;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.rx.RxOutboundHandler;

public class RxOutbound_Impl01 extends RxOutbound {
	

	/**
	 * Typical required NETWORK_OUTPUT_STARTING_CAPACITY is 16709. Instead, we add 
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int NETWORK_OUTPUT_STARTING_CAPACITY = 17408;

	RxConnection connection;
	
	public RxOutbound_Impl01(String name, HeWebConfiguration configuration, RxOutboundHandler handler) {
		super(name, configuration, handler);
		
		initializeNetworkBuffer(NETWORK_OUTPUT_STARTING_CAPACITY);
	}


	@Override
	public RxConnection getConnection() {
		return connection;
	}
	
	

}
