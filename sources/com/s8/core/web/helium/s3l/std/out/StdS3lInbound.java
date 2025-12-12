package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;

import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import com.s8.core.web.helium.rx.RxInbound;
import com.s8.core.web.helium.s3l.S3lInbound;
import com.s8.core.web.helium.s3l.S3lInboundHandler;
import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.std.CircularAutoMap;
import com.s8.core.web.helium.s3l.std.StdS3lConnection;
import com.s8.core.web.helium.utilities.ByteBufferFunction;

/**
 * 
 */
public class StdS3lInbound implements S3lInbound {


	private final StdS3lConnection s3lConnection;

	private final RxInbound rxInbound;

	private final S3lInboundHandler handler;


	final Cipher keyCipher;
	
	final Cipher dataCipher;


	final CircularAutoMap<SecretKey> secretKeys;

	long currentKeyIndex;

	SecretKey currentKey;


	/**
	 * buffer is left in write mode, except when preparing it for read...
	 */
	ByteBuffer s3lBuffer;

	
	
	private Parsing parsing;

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

		
		this.keyCipher = Cipher.getInstance(S3lProtocol.KEY_ENCRYPTION_ALGO);

		this.dataCipher = Cipher.getInstance(S3lProtocol.DATA_ENCRYPTION_ALGO);

		secretKeys = new CircularAutoMap<SecretKey>(SecretKey.class, 8);


		currentKeyIndex = secretKeys.append(initialKey);
		currentKey = initialKey;

		s3lBuffer = ByteBuffer.allocateDirect(handler.getRequiredInitialS3lBufferCapacity());
		
		/* initial by stating with a parsing */
		parsing = new FrameHeaderParsing();

	}



	@Override
	public RxInbound getInbound() {
		return rxInbound;
	}


	@Override
	public int getRequiredInitialNetworkBufferCapacity() {
		return S3lProtocol.DEFAULT_NETWORK_BUFFER_CAPACITY;
	}


	@Override
	public void onReceived(int nBytes) throws IOException {
		try {
			
			/* initialize */
			
			boolean hasReceivedPayload = false;
			boolean isExhausted = false;
			
			while(!isExhausted) {
			
				/* actually parse here */
				int output = parsing.parse(this, rxInbound.getNetworkBuffer());
				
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
			
			
			if(hasReceivedPayload) { handler.onReceived(); }
			
			/* always pump more bytes from network */
			rxInbound.receive();
			
		}
		catch(Exception exception) {
			exception.printStackTrace();
			throw new IOException("onReceived parsing failed, due to: "+exception.getMessage());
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
	
	
	void setKey(long index) {
		
	}
	
	

	@Override
	public <R, E extends Exception> R accessS3lBuffer(ByteBufferFunction<R, E> func) throws E {
		func.apply(s3lBuffer);
		return null;
	}


	@Override
	public void onRemotelyClosed() throws IOException {
		s3lConnection.close();
	}

	
	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		s3lConnection.close();
	}

	
	/**
	 * 
	 * @param inputLength
	 */
	void resizeBufferForCypherInput(int inputLength) {

		int minBufferSpaceRequired = dataCipher.getOutputSize(inputLength);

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
