package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.std.Http2ConnectionControllerV2;
import com.s8.core.web.helium.http2.std.Http2ConnectionV2;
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
	public Http2ConnectionV2 createSslController(SslConnection sslConnection) { 
		Http2ConnectionV2 connection = new Http2ConnectionV2(sslConnection, name, 
				true, /* is server side */
				configuration);
		connection.bind(createHttp2Controller());
		return connection;
	}

	
	/**
	 * 
	 * @return
	 */
	public abstract Http2ConnectionControllerV2 createHttp2Controller();

}
