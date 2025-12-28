package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.rx.RxOutbound;
import com.s8.core.web.helium.s3l.S3lKey;
import com.s8.core.web.helium.s3l.S3lOutbound;
import com.s8.core.web.helium.s3l.S3lOutboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.std.CircularAutoMap;
import com.s8.core.web.helium.s3l.std.CypherUtilities;
import com.s8.core.web.helium.s3l.std.StdS3lConnection;

/**
 * 
 */
public class StdS3lOutbound implements S3lOutbound {


	/**
	 * Ratio of the output buffer capacity over the input capacity buffer. The bigger, the better since it prevents cloating the influx of bytes.
	 */
	public final static int DRAIN_RATIO = 4;

	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;


	/**
	 * 2^28 [0x10000000]
	 */
	public final static int MAX_PACKET_SIZE_WITH_SAME_KEY = 268435456;


	private final StdS3lConnection s3lConnection;

	private final RxOutbound rxOutbound;

	private final S3lOutboundHandler handler;


	final Cipher keyCipher;

	final Cipher cipher;


	final CircularAutoMap<SecretKey> secretKeys;

	long currentKeyIndex;

	SecretKey currentKey;


	/**
	 * buffer is left in WRITE mode, except when preparing it for read...
	 */
	ByteBuffer s3lBuffer;



	private Composing composingTask;


	int sameKeyBytecount;


	/**
	 * 
	 * @param s3lConnection
	 * @param rxOutbound
	 * @param initialKey
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchPaddingException
	 */
	public StdS3lOutbound(StdS3lConnection s3lConnection, RxOutbound rxOutbound, S3lOutboundHandler handler, SecretKey initialKey) 
			throws NoSuchAlgorithmException, NoSuchPaddingException {
		super();
		this.s3lConnection = s3lConnection;
		this.rxOutbound = rxOutbound;
		this.handler = handler;


		this.keyCipher = Cipher.getInstance(S3lProtocol.KEY_ENCRYPTION_ALGO);

		this.cipher = Cipher.getInstance(S3lProtocol.DATA_ENCRYPTION_ALGO);

		secretKeys = new CircularAutoMap<SecretKey>(SecretKey.class, 8);


		currentKeyIndex = secretKeys.append(initialKey);
		currentKey = initialKey;

		s3lBuffer = ByteBuffer.allocateDirect(Math.max(
				handler.getRequiredInitialS3lBufferCapacity(), S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY));

		/* initial by stating with a parsing */
		composingTask = new SwitchFrameComposing();

		sameKeyBytecount = 0;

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
		try {

			/* initialize */
			boolean isDrainingRequired = false;

			while(!isDrainingRequired) {

				/* actually parse here */
				int output = composingTask.compose(this, rxOutbound.getNetworkBuffer());

				if((output & Composing.SEND_NETWORK_BYTES) != 0) { 
					isDrainingRequired = true;
				}

				if((output & Composing.MOVE_TO_NEXT_ACTION) != 0) { 
					/* frame parsing went complete, so run a new one */
					composingTask = composingTask.getNextAction();
				}
				else {
					isDrainingRequired = true;
				}
			}


			/* Prepare buffer for writing */
			drainApplicationBytes();


			rxOutbound.send();	


		}
		catch(Exception exception) {
			exception.printStackTrace();
			throw new IOException("onReceived parsing failed, due to: "+exception.getMessage());
		}
	}


	/**
	 * Received bytes from the application side
	 */
	void drainApplicationBytes(){
		/* Prepare buffer for writing */
		s3lBuffer.compact();

		handler.onSending(s3lBuffer);

		/* Prepare buffer for reading */
		s3lBuffer.flip();
	}


	@Override
	public void onPostSending(int nBytesWritten) throws IOException {
		// TODO Auto-generated method stub

	}





	/**
	 * 
	 * @param index
	 * @param key
	 */
	void setNewKey(long index, SecretKey key) {
		this.currentKeyIndex = index;
		this.currentKey = key;
		this.secretKeys.put(index, key);	
	}


	void setKey(long index) {

	}




	@Override
	public void onFailed(IOException exception) {
		s3lConnection.close();
	}


	@Override
	public void onRemotelyClosed() {
		s3lConnection.close();
	}





	/**
	 * 
	 * @param inputLength
	 */
	void resizeS3lBuffer(int incomingBytecount) {

		int minBufferCapacityRequired = cipher.getOutputSize(DRAIN_RATIO * incomingBytecount);

		if(minBufferCapacityRequired > s3lBuffer.capacity()) {

			/* compute best new capacity */
			int newCapacity = s3lBuffer.capacity();
			while(minBufferCapacityRequired > newCapacity) { newCapacity = newCapacity * 2; }

			/* swap the new buffer with the current one */
			ByteBuffer newBuffer = ByteBuffer.allocateDirect(newCapacity);
			s3lBuffer.flip();
			newBuffer.put(s3lBuffer);
			s3lBuffer = newBuffer;
		}
	}



	byte[] generateInitializationVector() throws IOException {
		byte[] iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
		new SecureRandom().nextBytes(iv);

		GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
		try {
			cipher.init(Cipher.ENCRYPT_MODE, currentKey, spec);
		} catch (InvalidKeyException | InvalidAlgorithmParameterException e) {
			e.printStackTrace();
			throw new IOException("StdS3LOutput failed to generate initilization vector due to : " + e.getMessage());
		}

		return iv;
	}



	/**
	 * 
	 * @return true if key has effectively rotated
	 * @throws IOException 
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchPaddingException
	 */
	S3lKey generateNewKey() throws IOException {
		SecretKey key;
		try {
			key = CypherUtilities.createNewKey();
		} catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			throw new IOException("Failed to generate a new key, due to: "+e.getMessage());
		}
		long index = secretKeys.append(key);
		return new S3lKey(index, key);
	}

	
	void rotateKey(S3lKey key) {
		currentKeyIndex = key.index;
		currentKey = key.key;
	}

}
