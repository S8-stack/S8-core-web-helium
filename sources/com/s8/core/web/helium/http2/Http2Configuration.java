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
		
		return config;
	}
	
}
