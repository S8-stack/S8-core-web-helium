package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxServer;


/**
 * 
 * @author pierreconvert
 *
 */
public abstract class HTTP1_Server extends RxServer implements HTTP1_Endpoint {

	
	public HTTP1_Server(HeWebConfiguration configuration) {
		super(configuration);
	}

	@Override
	public abstract HTTP1_WebConfiguration getWebConfiguration();
	


}
