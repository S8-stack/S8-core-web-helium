package com.s8.core.web.helium.rx;

/**
 * 
 * @author pc
 *
 */
public interface RxConnection {

	

	public void receive();
	
	
	public void send();
	
	
	public RxInbound getInbound();
	
	
	public RxOutbound getOutbound();


	public void rx_initiateClosing();


	

}
