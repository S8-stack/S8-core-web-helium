package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.ShortBufferException;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.s3l.S3lInbound;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.utilities.ByteBufferFunction;

/**
 * 
 */
public class StdS3lInbound implements S3lInbound {


	private final StdS3lConnection s3lConnection;

	private final RxInbound rxInbound;

	private final S3lInboundHandler handler;


	private final Cipher cipher;


	final CircularAutoMap<SecretKey> secretKeys;

	private long currentKeyIndex;

	private SecretKey currentKey;


	/**
	 * buffer is left in write mode, except when preparing it for read...
	 */
	private ByteBuffer s3lBuffer;


	/**
	 * 
	 * @param s3lConnection
	 * @param rxInbound
	 * @param initialKey
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchPaddingException
	 */
	public StdS3lInbound(StdS3lConnection s3lConnection, RxInbound rxInbound, S3lInboundHandler handler, SecretKey initialKey) throws NoSuchAlgorithmException, NoSuchPaddingException {
		super();
		this.s3lConnection = s3lConnection;
		this.rxInbound = rxInbound;
		this.handler = handler;


		this.cipher = Cipher.getInstance(S3lProtocol.ALGO);

		secretKeys = new CircularAutoMap<SecretKey>(SecretKey.class, 8);


		currentKeyIndex = secretKeys.append(initialKey);
		currentKey = initialKey;

		s3lBuffer = ByteBuffer.allocateDirect(handler.getRequiredInitialS3lBufferCapacity());

	}



	@Override
	public RxInbound getInbound() {
		return rxInbound;
	}


	@Override
	public int getRequiredInitialNetworkBufferCapacity() {
		return 2 * handler.getRequiredInitialS3lBufferCapacity();
	}


	@Override
	public void onReceived(int nBytes) throws IOException {
		rxInbound.accessNetworkBuffer(networkBuffer -> {
			try {
				parse(networkBuffer);	
			}
			catch(Exception exception) {
				exception.printStackTrace();
				throw new IOException("onReceived parsing failed, due to: "+exception.getMessage());
			}
			return 0;
		});
	}


	private void parse(ByteBuffer networkBuffer) 
			throws IOException, 
			InvalidKeyException, 
			NoSuchAlgorithmException, 
			NoSuchPaddingException, 
			InvalidAlgorithmParameterException, 
			ShortBufferException, 
			IllegalBlockSizeException, 
			BadPaddingException 
	{
		int networkBufferRemaining = networkBuffer.remaining();


		/* <header> */
		if(networkBufferRemaining < 1) { throw new IOException("No space left to read header"); }
		byte header = networkBuffer.get();
		/* </header> */

		boolean hasNewKey = (header & S3lProtocol.HAS_NEW_KEY_MASK) != 0;
		int wrappingOverhead = S3lProtocol.BASE_OVERHEAD + (hasNewKey ? S3lProtocol.KEY_VALUE_BYTES_LENGTH : 0);
		if(networkBufferRemaining < wrappingOverhead) { throw new IOException("No space left to read header"); }

		/* <key-id> */
		long keyIndex = CypherUtilities.readKeyIndex(networkBuffer);
		/* </key-id> */

		/* <key> (optional) */
		
		/* passive rotate key if necessary */
		if(hasNewKey) {
			SecretKey newSecretKey = CypherUtilities.readKey(networkBuffer);

			this.currentKeyIndex = keyIndex;
			this.currentKey = newSecretKey;
			secretKeys.put(keyIndex, newSecretKey);	

		}
		else if(keyIndex != currentKeyIndex) {
			this.currentKeyIndex = keyIndex;
			this.currentKey = secretKeys.get(keyIndex);	
		}
		
		/* </key> */



		/* <initialization vector> */
		byte[] iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
		networkBuffer.get(iv);
		/* </initialization vector> */

		GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
		cipher.init(Cipher.DECRYPT_MODE, currentKey, spec);

		resizeBufferForCypherInput(networkBufferRemaining - wrappingOverhead + 32);

		cipher.doFinal(networkBuffer, s3lBuffer);
		
		handler.onReceived();
	}


	@Override
	public <R, E extends Exception> R accessS3lBuffer(ByteBufferFunction<R, E> func) throws E {
		func.apply(s3lBuffer);
		return null;
	}


	@Override
	public void onRemotelyClosed() throws IOException {
		// TODO Auto-generated method stub

	}

	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		// TODO Auto-generated method stub

	}



	/**
	 * 
	 * @param inputLength
	 */
	private void resizeBufferForCypherInput(int inputLength) {

		int minBufferSpaceRequired = cipher.getOutputSize(inputLength);

		if(minBufferSpaceRequired > s3lBuffer.remaining()) {
			int currentPayload = s3lBuffer.position();
			int newCapacity = s3lBuffer.capacity();

			/* compute best new capacity */
			while(minBufferSpaceRequired > newCapacity - currentPayload) {
				newCapacity = newCapacity * 2;
			}

			/* swap the new buffer with the current one */
			ByteBuffer newBuffer = ByteBuffer.allocate(newCapacity);
			s3lBuffer.flip();
			newBuffer.put(s3lBuffer);
			s3lBuffer = newBuffer;

		}
	}



	
}
