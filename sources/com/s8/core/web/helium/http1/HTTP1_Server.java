package com.s8.core.web.helium.http1;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConnection;
import com.s8.core.web.helium.rx.std.StdRxServer;


/**
 * 
 * @author pierreconvert
 *
 */
public abstract class HTTP1_Server extends StdRxServer implements HTTP1_Endpoint {

	
	private Http1Configuration configuration;
	
	public HTTP1_Server(HeWebConfiguration webConfiguration) {
		super(webConfiguration);
		
		this.configuration = webConfiguration.http1Layer;
	}

	
	@Override
	public Http1Connection createRxController(RxConnection rxConnection) {
		return new Http1Connection(rxConnection, configuration);
	}

}
