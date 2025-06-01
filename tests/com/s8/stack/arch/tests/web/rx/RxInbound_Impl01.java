package com.s8.stack.arch.tests.web.rx;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.rx.RxInboundHandler;

public class RxInbound_Impl01 extends RxInbound {
	

	/**
	 * Typical required NETWORK_INPUT_STARTING_CAPACITY is 16709. Instead, we add 
	 * security margin up to: 2^14+2^10 = 17408
	 */
	public final static int NETWORK_INPUT_STARTING_CAPACITY = 17408;

	RxConnection connection;
	
	public RxInbound_Impl01(String name, HeWebConfiguration configuration, RxInboundHandler handler) {
		super(name, configuration, handler);
		
		rxInitializeNetworkBuffer(NETWORK_INPUT_STARTING_CAPACITY);
	}


	@Override
	public RxConnection getConnection() {
		return connection;
	}

}
