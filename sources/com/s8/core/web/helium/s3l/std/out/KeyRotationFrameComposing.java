package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.ShortBufferException;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.s3l.S3lKey;
import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.S3lUtilities;



/**
 * 
 *
 * S3l = Symmetric Secure Socket Layer
 * 
 * +--------+--------------+----------------+-----------+-------------------------+------------------+
 * | props  | key-length   | 12-byte nonce  | key-index | key-value (any length)  | 16-byte tag      |
 * +--------+--------------+----------------+-----------+-------------------------+------------------+
 * ↑                                        ↑                   
 * position 0                           position 2+4+12 = 18
 * 
 */
public class KeyRotationFrameComposing implements Composing {

	
	
	
	private boolean isHeaderWritten = false;

	private int props;


	private PayloadState payloadMode = PayloadState.UNTOUCHED;

	private int toBeEncryptedBytecount;

	private final long keyIndex;
	
	private final byte[] keyBytes;
	
	private final int keyLength;

	
	private ByteBuffer applicationBuffer;
	

	public KeyRotationFrameComposing(S3lKey key) {
		super();
		this.keyIndex = key.index;
		this.keyBytes = key.key.getEncoded();
		this.keyLength = keyBytes.length;
	}



	/**
	 * 
	 */
	@Override
	public int compose(StdS3lOutbound outbound, ByteBuffer networkBuffer) throws IOException {
		int networkBufferRemaining = networkBuffer.remaining();


		/* we already know network buffer is not containing enough bytes to read a full frame */
		if(!isHeaderWritten) {
			if(networkBufferRemaining < S3lProtocol.KEY_ROTATION_HEADER_LENGTH) { return STOP | SEND_NETWORK_BYTES; }

			byte[] headerBytes = new byte[6];
			headerBytes[0] = (byte) props;
			

			/* key length */
			S3lUtilities.writeUInt31(keyLength, headerBytes, 2);
			
			toBeEncryptedBytecount = 8 + keyLength;
			
			networkBuffer.put(headerBytes);

			
			/* <initialization vector> (NOT optional) */
			byte[] iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
			outbound.randomNumberGenerator.nextBytes(iv);

			networkBuffer.put(iv);
			/* </initialization vector> */

			Cipher cipher = outbound.cipher;
			
			try {
				
				GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
				cipher.init(Cipher.ENCRYPT_MODE, outbound.currentKey, spec);
				
				/* authenticity checks */
				cipher.updateAAD(headerBytes);
				cipher.updateAAD(iv);
				
			} 
			catch (InvalidKeyException | InvalidAlgorithmParameterException e) {
				e.printStackTrace();
				throw new IOException("Failed to set initialization vector, due to : "+e.getMessage());
			}
			

			isHeaderWritten = true;
		}

		

		networkBufferRemaining = networkBuffer.remaining();
		if(payloadMode != PayloadState.COMPLETED) {
			
			if(payloadMode == PayloadState.UNTOUCHED) { 
				/* read data chunk */
				ByteBuffer applicationBuffer = ByteBuffer.allocateDirect(toBeEncryptedBytecount);
				applicationBuffer.putLong(keyIndex);
				applicationBuffer.put(keyBytes);
				applicationBuffer.flip();

				payloadMode = PayloadState.IN_PROGRESS;
			}
			
			int toBeProducedBytecount = outbound.cipher.getOutputSize(applicationBuffer.remaining());
			
			if(toBeProducedBytecount < networkBufferRemaining) {
								
				/* cipher */
				try {
					outbound.cipher.doFinal(applicationBuffer, networkBuffer);
					
				} catch (ShortBufferException | IllegalBlockSizeException | BadPaddingException e) {
					e.printStackTrace();
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				
				payloadMode = PayloadState.COMPLETED;
			}
			else {
				
				/* cipher */
				try {
					outbound.cipher.update(applicationBuffer, networkBuffer);

				} catch (ShortBufferException e) {
					e.printStackTrace();
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				payloadMode = PayloadState.IN_PROGRESS;
			}	
		}

		return MOVE_TO_NEXT_ACTION;

		/* </header> */
	}


	@Override
	public Composing getNextAction() {
		return new SwitchFrameComposing();
	}
	
	
	public int getProperties() {
		return props;
	}

}
