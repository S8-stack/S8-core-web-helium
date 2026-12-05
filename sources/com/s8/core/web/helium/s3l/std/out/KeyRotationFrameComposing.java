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

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;



/**
 * 
 *
 * S3l = Symmetric Secure Socket Layer
 * +--------+--------------+
 * | type   | properties   |
 * +--------+--------------+
 * 
 * 
 * then,
 * 
 * +--------+--------------+----------------+-----------+-------------------------+------------------+
 * | props  | key-length   | 12-byte nonce  | key-index | key-value (any length)  | 16-byte tag      |
 * +--------+--------------+----------------+-----------+-------------------------+------------------+
 * ↑                                        ↑                   
 * position 0                           position 2+4+12 = 18
 * 
 */
public class KeyRotationFrameComposing implements Composing {

	

	private boolean isSwitchWritten = false;
	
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
		

		/* <switch> */
		if(!isSwitchWritten) {

			if(networkBuffer.remaining() < 2) { return SEND_NETWORK_BYTES; }

			/* choose next frame type */
			int typeCode = S3lProtocol.KEY_ROTATION_FRAME_TYPE_CODE;
			networkBuffer.put((byte) typeCode);

			/* send properties */
			int properties = 0;
			networkBuffer.put((byte) properties);

			isSwitchWritten = true;
		}
		/* </switch> */
		
		
		/* we already know network buffer is not containing enough bytes to read a full frame */
		if(!isHeaderWritten) {
			int networkBufferRemaining = networkBuffer.remaining();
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
				LOG.record(EXCEPTION, KeyRotationFrameComposing.class, null, "Failed to set initialization vector", LOG.format(e));
				throw new IOException("Failed to set initialization vector, due to : "+e.getMessage());
			}
			

			isHeaderWritten = true;
		}

		

		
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
			int networkBufferRemaining = networkBuffer.remaining();
			
			if(toBeProducedBytecount < networkBufferRemaining) {
								
				/* cipher */
				try {
					outbound.cipher.doFinal(applicationBuffer, networkBuffer);
					
				} catch (ShortBufferException | IllegalBlockSizeException | BadPaddingException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, KeyRotationFrameComposing.class, null, "Failed to cipher", LOG.format(e));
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
					LOG.record(EXCEPTION, KeyRotationFrameComposing.class, null, "Failed to cipher", LOG.format(e));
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
