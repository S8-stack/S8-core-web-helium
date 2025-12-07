package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.ShortBufferException;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.s3l.S3lConnection;
import com.s8.core.web.helium.s3l.S3lInbound;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;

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


	private ByteBuffer buffer;

	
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
		
		buffer = ByteBuffer.allocateDirect(handler.getInitialBufferCapacity());
		
	}



	@Override
	public RxInbound getInbound() {
		return rxInbound;
	}


	@Override
	public int getInitialBufferCapacity() {
		return 2 * handler.getInitialBufferCapacity();
	}


	@Override
	public void onReceived(int nBytes) throws IOException {
		rxInbound.accessNetworkBuffer(networkBuffer -> {
			int networkBufferRemaining = networkBuffer.remaining();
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
		byte[] keyIdBytes = new byte[S3lProtocol.KEY_VALUE_BYTES_LENGTH];
		networkBuffer.get(keyIdBytes);

		long keyIndex = 
				(keyIdBytes[0] & 0x7fL) << 56 | 
				(keyIdBytes[1] & 0xffL) << 48 | 
				(keyIdBytes[2] & 0xffL) << 40 | 
				(keyIdBytes[3] & 0xffL) << 32 | 
				(keyIdBytes[4] & 0xffL) << 24 | 
				(keyIdBytes[5] & 0xffL) << 16 | 
				(keyIdBytes[6] & 0xffL) << 8 | 
				(keyIdBytes[7] & 0xffL);

		/* </key-id> */

		/* <key> (optional) */
		SecretKey newSecretKey = null;
		if(hasNewKey) {
			byte[] keyValueBytes = new byte[S3lProtocol.KEY_VALUE_BYTES_LENGTH];
			networkBuffer.get(keyValueBytes);
			newSecretKey = CypherModuleV2.fromKeyBytes(keyIdBytes);
		}
		/* </key> */


		/* passive rotate key if necessary */
		if(hasNewKey) {
			byte[] keyValueBytes = new byte[S3lProtocol.KEY_VALUE_BYTES_LENGTH];
			networkBuffer.get(keyValueBytes);

			this.currentKeyIndex = keyIndex;
			this.currentKey = newSecretKey;
			secretKeys.put(keyIndex, newSecretKey);	

		}
		else if(keyIndex != currentKeyIndex) {
			this.currentKeyIndex = keyIndex;
			this.currentKey = secretKeys.get(keyIndex);	
		}

		/* <initialization vector> */
		byte[] iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
		networkBuffer.get(iv);
		/* </initialization vector> */

		GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
		cipher.init(Cipher.DECRYPT_MODE, currentKey, spec);

		int minBufferSpaceRequired = cipher.getOutputSize(networkBufferRemaining - wrappingOverhead + 32);
		
		if(minBufferSpaceRequired > buffer.remaining()) {
			int bufferCapacity = buffer.capacity();
			ByteBuffer newBuffer = ByteBuffer.allocate(2 * bufferCapacity);
			newBuffer.put(buffer);
			
		}
		
		cipher.doFinal(networkBuffer, buffer);
	}



	@Override
	public void onRemotelyClosed() throws IOException {
		// TODO Auto-generated method stub

	}

	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		// TODO Auto-generated method stub

	}

}
