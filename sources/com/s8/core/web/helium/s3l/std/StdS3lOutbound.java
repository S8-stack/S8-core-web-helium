package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lOutbound;

/**
 * 
 */
public class StdS3lOutbound implements S3lOutbound {
	
	
	private final S3lConnection s3lConnection;
	
	private final RxOutbound rxOutbound;
	
	private final Lock secretLock;

	final CircularAutoMap<CypherUtilities> secrets;
	
	private long keyIndex;

	private CypherUtilities cypherModule;
	
	

	public StdS3lOutbound(S3lConnection s3lConnection, RxOutbound rxOutbound, CypherUtilities initialCypher) {
		super();
		this.s3lConnection = s3lConnection;
		this.rxOutbound = rxOutbound;
		
		this.secretLock = new ReentrantLock();
		secrets = new CircularAutoMap<CypherUtilities>(CypherUtilities.class, 8);
		
		keyIndex = secrets.append(initialCypher);
		cypherModule = initialCypher;
	}
	

	/**
	 * 
	 * @param keyIndex
	 * @param cypherModule
	 */
	public void setSecret(long keyIndex, CypherUtilities cypherModule) {
		secretLock.lock();
		try {
			this.keyIndex = keyIndex;
			this.cypherModule = cypherModule;
		} finally {
			secretLock.unlock();
		}
	}


	@Override
	public RxOutbound getOutbound() {
		return rxOutbound;
	}

	@Override
	public int getRequiredInitialNetworkBufferCapacity() {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public void onPreSending() throws IOException {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void onPostSending(int nBytesWritten) throws IOException {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void onRemotelyClosed() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void onFailed(IOException exception) {
		// TODO Auto-generated method stub
		
	}

}
