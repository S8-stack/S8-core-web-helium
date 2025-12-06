package com.s8.core.web.helium.rx;

import java.io.IOException;


/**
 * reactive web server 
 * @author pc
 *
 */
public interface RxServer extends RxEndpoint {


	/**
	 * 
	 * @param selector
	 * @param channel
	 * @return
	 * @throws IOException
	 */
	public abstract RxConnectionController createRxController(RxConnection connection);


}
