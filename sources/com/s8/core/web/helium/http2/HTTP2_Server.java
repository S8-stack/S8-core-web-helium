package com.s8.core.web.helium.http2;

import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.v1.Http2Connection;
import com.s8.core.web.helium.http2.v1.Http2ConnectionController;
import com.s8.core.web.helium.http2.v1.hpack.HPACK_Context;
import com.s8.core.web.helium.ssl.SslConnection;
import com.s8.core.web.helium.ssl.SslServer;

/**
 * 
 * @author pc
 *
 */
public abstract class HTTP2_Server extends SslServer implements HTTP2_Endpoint {

	/**
	 * HPACK context
	 */
	private HPACK_Context hpackContext;

	private Http2Configuration configuration;

	public HTTP2_Server(HeWebConfiguration webConfiguration) throws Exception {
		super(webConfiguration);

		configuration = webConfiguration.http2Layer;

		// initialize
		hpackContext = new HPACK_Context(configuration.isHPACKVerbose);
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
	public HPACK_Context HPACK_getContext() {
		return hpackContext;
	}

	@Override
	public Http2Connection createSslController(SslConnection sslConnection) { 
		Http2Connection connection = new Http2Connection(sslConnection, name, 
				true, /* is server side */
				hpackContext, 
				configuration);
		connection.bind(createHttp2Controller());
		return connection;
	}

	
	/**
	 * 
	 * @return
	 */
	public abstract Http2ConnectionController createHttp2Controller();

}
