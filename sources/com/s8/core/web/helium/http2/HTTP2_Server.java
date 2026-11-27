package com.s8.core.web.helium.http2;

import com.s8.core.arch.silicon.Event;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;

/**
 * 
 * @author pc
 *
 */
public abstract class HTTP2_Server implements HTTP2_Endpoint {

	
	private final HeEndpoint sslServer;

	private Http2Configuration configuration;
	
	
	public HTTP2_Server(HeEndpoint sslServer, HeWebConfiguration webConfiguration) throws Exception {
		super();
		this.sslServer = sslServer;
		configuration = webConfiguration.http2Layer;
		
		sslServer.bindHandler(sslConnection -> {
			StdHttp2Connection connection = new StdHttp2Connection(sslConnection, sslServer.getName(), 
					true, /* is server side */
					configuration);
			connection.bind(createHttp2Controller());
			return connection;
		});
	}

	@Override
	public void start() throws Exception {
		startHTTP2();
		sslServer.start();
	}

	public void startHTTP2() throws Exception {

	}



	
	/**
	 * 
	 * @return
	 */
	public abstract StdHttp2ConnectionController createHttp2Controller();


	@Override
	public void stop(Event stopping) throws Exception {
		sslServer.stop(stopping);
	}

	@Override
	public String getName() {
		return sslServer.getName();
	}


}
