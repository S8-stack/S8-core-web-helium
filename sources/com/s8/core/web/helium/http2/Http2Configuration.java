package com.s8.core.web.helium.http2;

import java.io.File;
import java.nio.file.Path;

import com.s8.core.io.xml.annotations.XML_SetElement;
import com.s8.core.io.xml.annotations.XML_Type;
import com.s8.core.io.xml.codebase.XML_Codebase;

@XML_Type(root = true, name="HTTP2_WebConfiguration", sub= {})
public class Http2Configuration {
	

	public long timeout = 10;
	
	public boolean isHTTP2Verbose;

	public boolean isHPACKVerbose;
	
	public boolean isHuffmanEncoding;


	@XML_SetElement(tag="HPACK-isVerbose")
	public void setHPACKVerbose(boolean isVerbose) {
		this.isHPACKVerbose = isVerbose;
	}

	@XML_SetElement(tag="HPACK-isHuffmanEncoding")
	public void setHuffmanEncoding(boolean isEncoding) {
		this.isHuffmanEncoding = isEncoding;
	}
	
	@XML_SetElement(tag="HTTP2-isVerbose")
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
}
