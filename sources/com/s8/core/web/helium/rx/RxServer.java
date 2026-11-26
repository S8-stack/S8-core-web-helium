package com.s8.core.web.helium.rx;

import java.io.IOException;

import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeConnectionHandler;
import com.s8.core.web.helium.HeException;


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
	 * @throws HeException 
	 * @throws IOException
	 */
	public abstract HeConnectionHandler createRxController(HeConnection connection) throws HeException;


}
