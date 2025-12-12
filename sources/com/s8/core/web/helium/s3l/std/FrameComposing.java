package com.s8.core.web.helium.s3l.std;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.ShortBufferException;

import com.s8.core.web.helium.s3l.S3lProtocol;

public class FrameComposing {
	
	
	private final StdS3lOutbound outbound;
	

	private boolean isHeaderWritten = false;
	
	private boolean isKeyWritten = false;
	
	private boolean isPayloadWritten = false;
	


	private final long keyIndex;
	
	private final boolean hasNewKey;
	
	private long bytesWritten = 0;
	
	
	
	/**
	 * 
	 * @param outbound
	 * @param isHeaderWritten
	 * @param isKeyWritten
	 * @param isPayloadWritten
	 */
	public FrameComposing(StdS3lOutbound outbound, long keyIndex, boolean hasKeyBeenRotated) {
		super();
		this.outbound = outbound;
		this.keyIndex = keyIndex;
		this.hasNewKey = hasKeyBeenRotated;
	}




	public boolean compose(ByteBuffer networkBuffer) 
			throws IOException, InvalidKeyException, InvalidAlgorithmParameterException, ShortBufferException, IllegalBlockSizeException, BadPaddingException
	{
		int networkBufferRemaining = networkBuffer.remaining();

	
		if(!isHeaderWritten) {
			if(networkBufferRemaining < 1) { return false; }
			
			byte header = 0;
			if(hasNewKey) { header |= S3lProtocol.HAS_NEW_KEY_MASK; }
			networkBuffer.put(header);
			
			isHeaderWritten = true;
		}
		
		if(!isKeyWritten) {
			int spaceRequired = S3lProtocol.KEY_ID_BYTES_LENGTH + (hasNewKey ? S3lProtocol.KEY_VALUE_BYTES_LENGTH : 0);
			if(networkBufferRemaining < spaceRequired) { return false; }

			/* <key-id> */
			CypherUtilities.writeKeyIndex(networkBuffer, keyIndex);
			/* </key-id> */
			
			if(hasNewKey) {
				SecretKey key = outbound.getCurrentKey();
				byte[] keyBytes = key.getEncoded();
				networkBuffer.put(keyBytes);
			}
			
			isKeyWritten = true;
		}
		
		if(!isPayloadWritten) {
			int spaceRequired = S3lProtocol.GCM_IV_BYTES_LENGTH + S3lProtocol.GCM_TAG_BYTES_LENGTH;
			if(networkBufferRemaining < spaceRequired) { return false; }
			
			byte[] iv = outbound.generateInitializationVector();
			networkBuffer.put(iv);
			
			outbound.cipher(networkBuffer);
			
			isPayloadWritten = true;
		}
		
		return isPayloadWritten;
	}
}
