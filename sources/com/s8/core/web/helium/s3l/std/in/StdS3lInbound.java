package com.s8.core.web.helium.s3l.std.in;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;

import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.std.CircularAutoMap;
import com.s8.core.web.helium.s3l.std.StdS3lConnection;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

/**
 * 
 */
public class StdS3lInbound implements HeInbound, HeInboundHandler {


	/**
	 * Ratio of the output buffer capacity over the input capacity buffer. The bigger, the better since it prevents cloating the influx of bytes.
	 */
	public final static int DRAIN_RATIO = 4;
	
	public final static int DEFAULT_INITIAL_BUFFER_CAPACITY = S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;
	

	private final StdS3lConnection s3lConnection;

	final HeInbound rxInbound;


	private HeInboundHandler handler;


	
	final Cipher cipher;


	final CircularAutoMap<SecretKey> secretKeys;

	long currentKeyIndex;

	SecretKey currentKey;


	/**
	 * buffer is left in WRITE mode, except when preparing it for read...
	 */
	ByteBuffer s3lBuffer;

	
	
	private Parsing parsing;

	/**
	 * 
	 * @param s3lConnection
	 * @param rxInbound
	 * @param initialKey
	 * @throws HeException 
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchPaddingException
	 */
	public StdS3lInbound(StdS3lConnection s3lConnection, HeInbound rxInbound) throws HeException {
		super();
		this.s3lConnection = s3lConnection;
		this.rxInbound = rxInbound;
		
		try {
			this.cipher = Cipher.getInstance(S3lProtocol.DATA_ENCRYPTION_ALGO);
		} catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, StdS3lInbound.class, null, "Failed to initialize S3L inbound", LOG.format(e));
			throw new HeException("Failed to initialize S3L inbound due to: "+e.getMessage());
		}

		secretKeys = new CircularAutoMap<SecretKey>(SecretKey.class, 8);
	}
	
	
	public void setHandler(HeInboundHandler handler) {
		this.handler = handler;
	}
	
	
	public void initialize(SecretKey initialKey) {
		currentKeyIndex = secretKeys.append(initialKey);
		currentKey = initialKey;

		s3lBuffer = ByteBuffer.allocateDirect(Math.max(
				getRequiredInitialS3lBufferCapacity(), S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY));
		
		/* initial by stating with a parsing */
		parsing = new SwitchFrameParsing();
	}


	/**
	 * 
	 * @return the required initial buffer capacity for the S3L layer.
	 */
	public int getRequiredInitialS3lBufferCapacity() {
		return S3lProtocol.DEFAULT_APPLICATION_BUFFER_CAPACITY;
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		return S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;
	}


	@Override
	public void onReceived(ByteBuffer buffer) {
		try {
			
			/* initialize */
			
			boolean hasReceivedPayload = false;
			boolean isExhausted = false;
			
			while(!isExhausted) {
			
				/* actually parse here */
				int output = parsing.parse(this, buffer);
				
				if((output & Parsing.HAS_RECEIVED_PAYLOAD) != 0) { 
					hasReceivedPayload = true;
				}
				
				if((output & Parsing.MOVE_TO_NEXT_ACTION) != 0) { 
					/* frame parsing went complete, so run a new one */
					parsing = parsing.getNextAction();
				}
				else {
					isExhausted = true;
				}
			}
			
			
			if(hasReceivedPayload) { 
			
				/* Put buffer in READ mode */
				s3lBuffer.flip();
				
				handler.onReceived(s3lBuffer);
				
				/* Return buffer in WRITE mode */
				s3lBuffer.compact();
				
			}
			
			/* always pump more bytes from network */
			rxInbound.receive();
			
		}
		catch(IOException | RuntimeException exception) {
			exception.printStackTrace();
			LOG.record(EXCEPTION, StdS3lInbound.class, null, "S3L inbound IO failure", LOG.format(exception));
			s3lConnection.close();
			s3lConnection.handler.onClosed(HeEvent.S3D_IO_FAILED);
		}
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
	
	
	public void setInitialKey(SecretKey key) {
		secretKeys.put(0L, key);
		
		this.currentKeyIndex = 0L;
		this.currentKey = key;
	}
	
	public void setKey(long index, SecretKey key) {
		secretKeys.put(index, key);
	}
	
	public void setCurrentKey(long index) {
		this.currentKeyIndex = index;
		this.currentKey = secretKeys.get(index);
	}
	
	

	/*
	@Override
	public <R, E extends Exception> R accessS3lBuffer(ByteBufferFunction<R, E> func) throws E {
		func.apply(s3lBuffer);
		return null;
	}
	*/


	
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


	@Override
	public String getName() {
		return rxInbound.getName();
	}



	@Override
	public void receive() {
		rxInbound.receive();
	}


	@Override
	public String composeBufferInfo() {
		// TODO Auto-generated method stub
		return null;
	}


	@Override
	public ByteBuffer getBuffer() {
		return s3lBuffer;
	}


	@Override
	public HeByteBufferInfo getBufferInfo() {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public void increaseBufferCapacity(int nc) {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public boolean hasRemaingNetworkBytes() {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public byte[] purgeBytes() {
		throw new RuntimeException("Not implemented yet");
	}


	@Override
	public void onReinitializing() {
		throw new RuntimeException("Not implemented yet");
	}


}
