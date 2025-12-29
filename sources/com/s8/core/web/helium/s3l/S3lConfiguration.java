package com.s8.core.web.helium.s3l;

import java.io.File;
import java.nio.file.Path;

import com.s8.base.io.xml.annotations.XML_SetElement;
import com.s8.base.io.xml.annotations.XML_Type;
import com.s8.base.io.xml.codebase.XML_Codebase;


/**
 * 
 */
@XML_Type(root = true, name="S3lProperties", sub= {})
public class S3lConfiguration {

	private Path root;
	
	public String name = "unnamed";
	
	public boolean isVerbose = false;

	private String key0;

	private long timeout = 1800;

	
	public String getName() {
		return name;
	}
	
	public int getTimeout() {
		return (int) timeout;
	}

	public boolean isVerbose() {
		return isVerbose;
	}
	
	
	/**
	 * 
	 * @param root
	 */
	public void setRoot(Path root) {
		this.root = root;
	}

	@XML_SetElement(name="is-verbose")
	public void setSSLVerbose(boolean isVerbose) {
		this.isVerbose = isVerbose;
	}
	

	@XML_SetElement(name="initial-key")
	public void setInitialKey(String key) {
		this.key0 = key;
	}

	@XML_SetElement(name="timeout")
	public void setTimeout(long timeout) {
		this.timeout = timeout;
	}

	@XML_SetElement(name="name")
	public void setName(String name) {
		this.name = name;
	}
	


	/**
	 * 
	 * @return
	 */
	public String getInitialSecretKey() {
		return key0;
	}

	
	
	public static S3lConfiguration load(Path root, String pathname) throws Exception {
		XML_Codebase context = XML_Codebase.from(S3lConfiguration.class);
		S3lConfiguration configuration = (S3lConfiguration) context.deserialize(root.resolve(pathname).toFile());
		configuration.setRoot(root);
		return configuration;
	}
	
	public static S3lConfiguration load(String pathname) throws Exception {
		XML_Codebase context = XML_Codebase.from(S3lConfiguration.class);
		return (S3lConfiguration) context.deserialize(new File(pathname));
	}
	
	
	
	@Override
	public S3lConfiguration clone() {
		
		S3lConfiguration config = new S3lConfiguration();
		
		config.name = name;
		config.key0 = key0;
		config.root = root;
		config.isVerbose = isVerbose;
		
		return config;
	}
	
	
	/**
	 * 
	 * @param source
	 * @return
	 */
	public static String[] cloneStringArray(String[] source) {
		if(source != null) {
			int n = source.length;
			String[] target = new String[n];
			for(int i = 0; i<n; i++) { target[i] = source[i]; }
			return target;
		}
		else {
			return null;
		}
	}
}
