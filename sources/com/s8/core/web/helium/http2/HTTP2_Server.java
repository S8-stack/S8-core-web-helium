package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.std.StdHttp2ConnectionController;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslServer;

/**
 * 
 * @author pc
 *
 */
public abstract class HTTP2_Server extends SslServer implements HTTP2_Endpoint {


	private Http2Configuration configuration;

	public HTTP2_Server(HeWebConfiguration webConfiguration) throws Exception {
		super(webConfiguration);

		configuration = webConfiguration.http2Layer;
	}

	@Override
	public void start() throws Exception {
		startHTTP2();
		startSSL();
		startRxLayer();
	}

	public void startHTTP2() throws Exception {

	}


	@Override
	public StdHttp2Connection createConnectionHandler(SslConnection sslConnection) { 
		StdHttp2Connection connection = new StdHttp2Connection(sslConnection, name, 
				true, /* is server side */
				configuration);
		connection.bind(createHttp2Controller());
		return connection;
	}

	
	/**
	 * 
	 * @return
	 */
	public abstract StdHttp2ConnectionController createHttp2Controller();

}
