package com.s8.core.web.helium.s3l;

import javax.crypto.SecretKey;

public class S3lKey {

	public final long index;
	
	public final SecretKey key;
	

	public S3lKey(long index, SecretKey key) {
		super();
		this.index = index;
		this.key = key;
	}
	
	
}
