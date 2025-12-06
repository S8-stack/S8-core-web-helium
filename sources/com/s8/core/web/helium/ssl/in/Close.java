package com.s8.core.web.helium.ssl.in;

import javax.net.ssl.SSLException;

public class Close extends Step {

	public Close(StdSslInbound inbound) {
		super(inbound);
	}

	@Override
	public void take() {
		

		try {
			in.engine.closeInbound();
		} catch (SSLException e) {
			// e.printStackTrace();
			// --> javax.net.ssl.SSLException: closing inbound before receiving peer's
			// close_notify
			// We don't care...
		}

		in.engine.closeOutbound();

		in.sslConnection.ssl_close();
	}

}
