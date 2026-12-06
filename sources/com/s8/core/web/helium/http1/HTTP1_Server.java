package com.s8.core.web.helium.http1;


import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeWebConfiguration;


/**
 * 
 * @author pierreconvert
 *
 */
public class HTTP1_Server {

	
	private final HeEndpoint rxServer;
	
	private Http1Configuration configuration;
	
	
	public HTTP1_Server(HeEndpoint rxServer, HeWebConfiguration webConfiguration) {
		super();
		this.rxServer = rxServer;
		this.configuration = webConfiguration.http1Layer;
		
		
		this.rxServer.bindHandler(connection -> createRxController(connection));
	}

	
	
	public Http1Connection createRxController(HeConnection rxConnection) {
		Http1Connection http1Connection = new Http1Connection(rxConnection, configuration);
		return http1Connection;
	}




	public void start() throws Exception {
		rxServer.start();
	}



	public void stop(SiEventListener stopping) throws Exception {
		rxServer.stop(stopping);
	}



	public String getName() {
		return rxServer.getName();
	}

}
