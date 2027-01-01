package com.s8.core.web.helium.http1;

import com.s8.base.io.xml.annotations.XML_SetElement;
import com.s8.base.io.xml.annotations.XML_Type;


@XML_Type(root = true, name="HTTP1_WebConfiguration", sub= {})
public class Http1Configuration {

	/**
	 * Delay (in milliseconds) granted to a client for sending a complete request; also
	 * closes the connections left idle (0: never)
	 */
	public long requestTimeout = 30000;

	/**
	 * Maximum size of the request line and headers
	 */
	public int maxRequestHeadSize = 16384;

	/**
	 * Maximum number of responses waiting for a client which sends requests without
	 * reading the responses
	 */
	public int maxPendingResponses = 64;


	public Http1Configuration() {
		super();
	}


	@XML_SetElement(name="request-timeout")
	public void setRequestTimeout(long delay) {
		this.requestTimeout = delay;
	}

	@XML_SetElement(name="max-request-head-size")
	public void setMaxRequestHeadSize(int size) {
		this.maxRequestHeadSize = size;
	}
}
