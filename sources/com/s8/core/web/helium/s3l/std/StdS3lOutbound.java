package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.ShortBufferException;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lOutbound;
import com.s8.core.web.helium.s3l.S3lOutboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;

/**
 * 
 */
public class StdS3lOutbound implements S3lOutbound {
	
	
	private final S3lConnection s3lConnection;
	
	private final RxOutbound rxOutbound;
	
	private final S3lOutboundHandler handler;
	

	final CircularAutoMap<SecretKey> secretKeys;
	
	private long currentKeyIndex;

	private SecretKey currentKey;
	
	private long keyIndex;

	private final Cipher cipher;
	
	int bytecountSinceLastKeyRotation = 0;
	
	private int bytecountBetweenKeyRotation;
	


	/**
	 * buffer is left in write mode, except when preparing it for read...
	 */
	private ByteBuffer s3lBuffer;
	
	private FrameComposing frameComposing;

	public StdS3lOutbound(S3lConnection s3lConnection, RxOutbound rxOutbound, S3lOutboundHandler handler, SecretKey initialSecretKey, int bytecountBetweenKeyRotation) 
			throws NoSuchAlgorithmException, NoSuchPaddingException {
		super();
		this.s3lConnection = s3lConnection;
		this.rxOutbound = rxOutbound;
		this.handler = handler;

		this.cipher = Cipher.getInstance(S3lProtocol.ALGO);
		
		secretKeys = new CircularAutoMap<SecretKey>(SecretKey.class, 8);

		currentKey = initialSecretKey;
		currentKeyIndex = secretKeys.append(initialSecretKey);


		s3lBuffer = ByteBuffer.allocateDirect(handler.getRequiredInitialS3lBufferCapacity());
		
		this.bytecountBetweenKeyRotation = bytecountBetweenKeyRotation;
		
		frameComposing = null;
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
		return S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;
	}
	
	@Override
	public void onPreSending() throws IOException {
		
		if(frameComposing == null) { issueFrameComposing(); }
		boolean isExhausted = false;
		while(!isExhausted) {
			boolean isCompleted;
			try {
				isCompleted = frameComposing.compose(rxOutbound.getNetworkBuffer());
			} 
			catch (InvalidKeyException | InvalidAlgorithmParameterException | IOException e) {
				e.printStackTrace();
				throw new IOException("Composing failed due to: "+e.getMessage());
			}
			if(isCompleted) {
				issueFrameComposing();
			}
			else {
				isExhausted = true;
			}
		}
	}
	
	
	private void issueFrameComposing() throws IOException {
		boolean hasKeyBeenRotated = false;
		try {
			 hasKeyBeenRotated = rotateKey();
		} catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			throw new IOException();
		}
		frameComposing = new FrameComposing(this, hasKeyBeenRotated);
	}
	
	
	
	private void compose(ByteBuffer networkBuffer) {
		
		
		
		boolean isKeyRotationNeeded = bytecountSinceLastKeyRotation > bytecountBetweenKeyRotation;
		
		
		
		if(networkBufferRemaining < 1) { throw new IOException("No space left to read header"); }
		byte header = networkBuffer.get();

		boolean hasNewKey = (header & S3lProtocol.HAS_NEW_KEY_MASK) != 0;
		int wrappingOverhead = S3lProtocol.BASE_OVERHEAD + (hasNewKey ? S3lProtocol.KEY_VALUE_BYTES_LENGTH : 0);
		if(networkBufferRemaining < wrappingOverhead) { throw new IOException("No space left to read header"); }
		
	}
	
	
	/**
	 * 
	 * @return true if key has effectively rotated
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchPaddingException
	 */
	boolean rotateKey() throws NoSuchAlgorithmException, NoSuchPaddingException {
		if(bytecountSinceLastKeyRotation > bytecountBetweenKeyRotation) {
			
			SecretKey newSecretKey = CypherUtilities.createNewKey();
			long newKeyIndex = secretKeys.append(newSecretKey);
			currentKeyIndex = newKeyIndex;
			currentKey = newSecretKey;
			
			/* reset counter */
			bytecountSinceLastKeyRotation = 0; 
			return true;
		}
		else {
			return false;
		}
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


	SecretKey getCurrentKey() {
		return currentKey;
	}
	

	byte[] generateInitializationVector() throws InvalidKeyException, InvalidAlgorithmParameterException {
		byte[] iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
		new SecureRandom().nextBytes(iv);
		
		GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
		cipher.init(Cipher.ENCRYPT_MODE, currentKey, spec);
		
		return iv;
	}
	
	/**
	 * 
	 * @param networkBuffer
	 * @throws ShortBufferException
	 * @throws IllegalBlockSizeException
	 * @throws BadPaddingException
	 */
	void cipher(ByteBuffer networkBuffer) throws ShortBufferException, IllegalBlockSizeException, BadPaddingException {
		s3lBuffer.flip();
		
		int position = s3lBuffer
		cipher.doFinal(networkBuffer, s3lBuffer);
		bytecountSinceLastKeyRotation += (networkBufferRemaining - S3lProtocol.GCM_IV_BYTES_LENGTH - S3lProtocol.GCM_TAG_BYTES_LENGTH);
		
		
		
	}

}
