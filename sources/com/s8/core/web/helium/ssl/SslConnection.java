package com.s8.core.web.helium.ssl;

import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.RxConnectionHandler;

public abstract class SslConnection extends RxConnectionHandler  {
	
	

	
	public SslConnection(RxConnection rxConnection) {
		super(rxConnection);
	}
	
	
	public abstract SslInbound getInbound();
	
	
	public abstract SslOutbound getOutbound();



	public abstract void send();
	
	
	public abstract void resume();


	public abstract void close();


}
