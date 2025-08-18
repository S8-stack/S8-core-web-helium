package com.s8.core.web.helium.rx;

import com.s8.core.web.helium.rx.in.RxInboundController;
import com.s8.core.web.helium.rx.out.RxOutboundController;

public abstract class RxConnectionController {
	

	public RxConnection rxConnection;

	
	protected abstract void initialize();
	
	public abstract RxInboundController getRxInboundController();
	
	public abstract RxOutboundController getRxOutboundController();

	
	
}
