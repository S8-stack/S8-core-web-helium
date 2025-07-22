package com.s8.core.web.helium.rx;

import com.s8.core.web.helium.rx.in.RxOutboundController;
import com.s8.core.web.helium.rx.out.RxInboundController;

public abstract class RxConnectionController {
	

	public RxConnection rxConnection;

	public abstract void onBound();
	
	public abstract RxInboundController getInboundHandler();
	
	public abstract RxOutboundController getOutboundHandler();

	
	protected abstract void initialize();
	
}
