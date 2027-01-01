package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.s3l.S3lKey;
import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.std.CircularAutoMap;
import com.s8.core.web.helium.s3l.std.CypherUtilities;
import com.s8.core.web.helium.s3l.std.StdS3lConnection;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

/**
 * 
 */
public class StdS3lOutbound implements HeOutbound, HeOutboundHandler {


	/**
	 * Ratio of the output buffer capacity over the input capacity buffer. The bigger, the better since it prevents cloating the influx of bytes.
	 */
	public final static int DRAIN_RATIO = 4;

	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;


	/**
	 * 2^28 [0x10000000]
	 */
	//public final static int MAX_PACKET_SIZE_WITH_SAME_KEY = 268435456;
	public final static int MAX_BYTECOUNT_WITH_SAME_KEY = 2000;


	private final StdS3lConnection s3lConnection;
	
	final HeOutbound rxOutbound;

	private HeOutboundHandler handler;


	final Cipher cipher;
	final SecureRandom randomNumberGenerator;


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
	public StdS3lOutbound(StdS3lConnection s3lConnection, HeOutbound outbound) throws HeException {
		super();
		this.s3lConnection = s3lConnection;
		this.rxOutbound = outbound;

		try {
			this.cipher = Cipher.getInstance(S3lProtocol.DATA_ENCRYPTION_ALGO);
		} catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdS3lOutbound.class, null, "Failed to initialize S3L outbound", LOG.format(e));
			throw new HeException("Failed to initialize S3L outbound due to: "+e.getMessage());
		}

		secretKeys = new CircularAutoMap<SecretKey>(SecretKey.class, 8);
		
		randomNumberGenerator = new SecureRandom();
	}

	
	public void setHandler(HeOutboundHandler handler) {
		this.handler = handler;
	}
	
	
	public void initialize(SecretKey initialKey) {

		currentKeyIndex = secretKeys.append(initialKey);
		currentKey = initialKey;

		s3lBuffer = ByteBuffer.allocateDirect(Math.max(
				getRequiredInitialS3lBufferCapacity(), S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY));
		
		s3lBuffer.flip();

		/* initial by starting with a parsing */
		composingTask = new SwitchFrameComposing();

		sameKeyBytecount = 0;
	}



	@Override
	public int getRequiredInitialBufferCapacity() {
		return S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;
	}
	

	public int getRequiredInitialS3lBufferCapacity() {
		return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
	}



	@Override
	public void onSending(ByteBuffer buffer) {
		try {

			/* Prepare buffer for writing */
			drainApplicationBytes();
			
			/* initialize */
			boolean isDrainingRequired = false;
			//boolean isSendingRequired = false;

			while(!isDrainingRequired) {

				/* actually compose here */
				int output = composingTask.compose(this, rxOutbound.getBuffer());

				/*
				if((output & Composing.SEND_NETWORK_BYTES) != 0) { 
					//isSendingRequired = true; -> always on
				}
				*/

				if((output & Composing.MOVE_TO_NEXT_ACTION) != 0) { 
					/* frame parsing went complete, so run a new one */
					composingTask = composingTask.getNextAction();
				}
				else if((output & Composing.WAIT_APPLICATION_BYTES) != 0) {
					isDrainingRequired = true;
				}
				else {
					isDrainingRequired = true;
				}
			}

			
			if(isDrainingRequired) {
				/* Prepare buffer for writing */
				drainApplicationBytes();
			}

			rxOutbound.send();	

		}
		catch(IOException | RuntimeException exception) {
			exception.printStackTrace();
			LOG.record(EXCEPTION, StdS3lOutbound.class, null, "S3L outbound IO failure", LOG.format(exception));
			s3lConnection.close();
			s3lConnection.onClosed(HeEvent.S3D_IO_FAILED);
		}
	}


	/**
	 * Received bytes from the application side
	 * @return the number of bytes added to the buffer
	 */
	int drainApplicationBytes(){
		/* Prepare buffer for writing */
		s3lBuffer.compact();

		int p = s3lBuffer.position();
		
		handler.onSending(s3lBuffer);

		int nb = s3lBuffer.position() - p;
		
		/* Prepare buffer for reading */
		s3lBuffer.flip();
		
		return nb;
	}


	@Override
	public void onSent(int nBytesWritten) {

	}


	@Override
	public void send() {
		rxOutbound.send();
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
			LOG.record(EXCEPTION, StdS3lOutbound.class, null, "Failed to generate a new key", LOG.format(e));
			throw new IOException("Failed to generate a new key, due to: "+e.getMessage());
		}
		long index = secretKeys.append(key);
		return new S3lKey(index, key);
	}

	
	void rotateKey(S3lKey key) {
		currentKeyIndex = key.index;
		currentKey = key.key;
	}


	@Override
	public String getName() {
		return rxOutbound.getName();
	}


	@Override
	public ByteBuffer getBuffer() {
		return s3lBuffer;
	}


	@Override
	public int getBufferPosition() {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public HeByteBufferInfo getBufferInfo() {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public String composeBufferInfo() {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public void increaseNetworkBufferCapacity(int nc) {
		throw new RuntimeException("Not implemented yet");
		
	}


	@Override
	public void flush() {
		throw new RuntimeException("Not implemented yet");
	}

}
