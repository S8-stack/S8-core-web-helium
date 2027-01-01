package com.s8.core.web.helium.http2;

import java.io.File;
import java.nio.file.Path;

import com.s8.base.io.xml.annotations.XML_SetElement;
import com.s8.base.io.xml.annotations.XML_Type;
import com.s8.base.io.xml.codebase.XML_Codebase;

@XML_Type(root = true, name="HTTP2_WebConfiguration", sub= {})
public class Http2Configuration {
	

	public long timeout = 10;
	
	public boolean isHTTP2Verbose = false;

	public boolean isHPACKVerbose = false;
	
	public boolean isHuffmanEncoding = false;


	/* <limits> what a server accepts from one connection */

	/**
	 * Delay (in milliseconds) granted to a client for sending its first request,
	 * and then, once a request or a frame is begun, for making it progress. The
	 * connection is closed beyond (0: never). A connection that is idle between two
	 * requests is NOT concerned.
	 */
	public long requestTimeout = 30000;

	/**
	 * Maximum number of bytes of request bodies kept in memory for a connection,
	 * all its streams included. The stream that exceeds it is reset.
	 */
	public long maxRequestBodySize = 16 * 1024 * 1024;

	/**
	 * Maximum size of the headers of a message, both compressed and once decoded (as
	 * defined by SETTINGS_MAX_HEADER_LIST_SIZE: name + value + 32 for each header)
	 */
	public int maxHeaderListSize = 65536;

	/**
	 * Maximum number of streams reset or refused per 30 seconds ("rapid reset" attack)
	 */
	public int maxStreamResets = 500;

	/**
	 * Maximum number of frames which cost an answer or carry nothing (PING, SETTINGS,
	 * empty DATA or CONTINUATION) per 30 seconds
	 */
	public int maxControlFrames = 1000;

	/* </limits> */



	@XML_SetElement(name="HPACK-isVerbose")
	public void setHPACKVerbose(boolean isVerbose) {
		this.isHPACKVerbose = isVerbose;
	}

	@XML_SetElement(name="HPACK-isHuffmanEncoding")
	public void setHuffmanEncoding(boolean isEncoding) {
		this.isHuffmanEncoding = isEncoding;
	}
	
	@XML_SetElement(name="is-verbose")
	public void setHTTP2Verbose(boolean isVerbose) {
		this.isHTTP2Verbose = isVerbose;
	}
	
	
	@XML_SetElement(name="request-timeout")
	public void setRequestTimeout(long delay) {
		this.requestTimeout = delay;
	}

	@XML_SetElement(name="max-request-body-size")
	public void setMaxRequestBodySize(long size) {
		this.maxRequestBodySize = size;
	}

	@XML_SetElement(name="max-header-list-size")
	public void setMaxHeaderListSize(int size) {
		this.maxHeaderListSize = size;
	}

	@XML_SetElement(name="max-stream-resets")
	public void setMaxStreamResets(int n) {
		this.maxStreamResets = n;
	}

	@XML_SetElement(name="max-control-frames")
	public void setMaxControlFrames(int n) {
		this.maxControlFrames = n;
	}


	/**
	 * 
	 * @param pathname
	 * @return
	 * @throws Exception
	 */
	public static Http2Configuration load(File file) throws Exception {
		XML_Codebase context = XML_Codebase.from(Http2Configuration.class);
		return (Http2Configuration) context.deserialize(file);
	}
	
	
	/**
	 * 
	 * @param root
	 * @param pathname
	 * @return
	 * @throws Exception
	 */
	public static Http2Configuration load(Path root, String pathname) throws Exception {
		return load(root.resolve(pathname).toFile());
	}
	
	
	/**
	 * 
	 * @param pathname
	 * @return
	 * @throws Exception
	 */
	public static Http2Configuration load(String pathname) throws Exception {
		return load(new File(pathname));
	}
	
	
	@Override
	public Http2Configuration clone() {
		
		Http2Configuration config = new Http2Configuration();
		
		config.isHPACKVerbose = isHPACKVerbose;
		config.isHTTP2Verbose = isHTTP2Verbose;
		config.isHuffmanEncoding = isHuffmanEncoding;
		config.timeout = timeout;
		config.requestTimeout = requestTimeout;
		config.maxRequestBodySize = maxRequestBodySize;
		config.maxHeaderListSize = maxHeaderListSize;
		config.maxStreamResets = maxStreamResets;
		config.maxControlFrames = maxControlFrames;
		
		return config;
	}
	
}
