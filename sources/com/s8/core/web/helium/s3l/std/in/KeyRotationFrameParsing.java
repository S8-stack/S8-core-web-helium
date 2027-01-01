package com.s8.core.web.helium.s3l.std.in;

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

import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.S3lUtilities;
import com.s8.core.web.helium.s3l.std.CypherUtilities;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;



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
public class KeyRotationFrameParsing implements Parsing {

	
	

	private boolean isHeaderRead = false;

	private int props;

	private int keyLength;
	
	private long keyIndex;

	private PayloadState payloadMode = PayloadState.UNTOUCHED;

	private int totalPayloadBytecount;
	
	
	private byte[] decryptedPayloadBytes;
	
	private int alreadyReadBytecount;



	/**
	 * 
	 */
	@Override
	public int parse(StdS3lInbound inbound, ByteBuffer networkBuffer) throws IOException {
		int networkBufferRemaining = networkBuffer.remaining();


		/* we already know network buffer is not containing enough bytes to read a full frame */
		if(!isHeaderRead) {
			if(networkBufferRemaining < S3lProtocol.KEY_ROTATION_HEADER_LENGTH) { return STOP | RECEIVE_NETWORK_BYTES; }

			byte[] headerBytes = new byte[6];
			networkBuffer.get(headerBytes);

			props = headerBytes[0];
			//hasNewKey = (header & S3lProtocol.HAS_NEW_KEY_MASK) != 0;



			/* key length */
			keyLength = S3lUtilities.readUInt31(headerBytes, 2);
			if(keyLength != S3lProtocol.KEY_VALUE_BYTES_LENGTH) {
				throw new IOException("Invalid key length: "+keyLength);
			}
			
			
			
			/* <initialization vector> (NOT optional) */
			byte[] iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
			networkBuffer.get(iv);
			/* </initialization vector> */

			Cipher cipher = inbound.cipher;
			
			try {
				
				GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
				cipher.init(Cipher.DECRYPT_MODE, inbound.currentKey, spec);
				
				/* authenticity checks */
				cipher.updateAAD(headerBytes);
				cipher.updateAAD(iv);
				
			} 
			catch (InvalidKeyException | InvalidAlgorithmParameterException e) {
				e.printStackTrace();
				LOG.record(EXCEPTION, KeyRotationFrameParsing.class, null, "Failed to set initialization vector", LOG.format(e));
				throw new IOException("Failed to set initialization vector, due to : "+e.getMessage());
			}
			
			int size = cipher.getOutputSize(keyLength);
			decryptedPayloadBytes = new byte[size];

			isHeaderRead = true;
		}

		

		networkBufferRemaining = networkBuffer.remaining();
		if(payloadMode != PayloadState.COMPLETED) {
			
			if(payloadMode == PayloadState.UNTOUCHED) {
				totalPayloadBytecount = 8 + keyLength + S3lProtocol.GCM_TAG_BYTES_LENGTH;
				payloadMode = PayloadState.IN_PROGRESS;
			}
			
			if((totalPayloadBytecount - alreadyReadBytecount) < networkBufferRemaining) {
								
				/* decipher */
				try {
					
					/* read data chunk */
					byte[] encryptedBytes = new byte[totalPayloadBytecount - alreadyReadBytecount];
					networkBuffer.get(encryptedBytes);
					inbound.cipher.doFinal(encryptedBytes, 0, keyLength, decryptedPayloadBytes, alreadyReadBytecount);
					
					
					onDecryptedBody(inbound);
					

				} catch (ShortBufferException | IllegalBlockSizeException | BadPaddingException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, KeyRotationFrameParsing.class, null, "Failed to decipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				catch (InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, KeyRotationFrameParsing.class, null, "Failed to decipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}

				payloadMode = PayloadState.COMPLETED;
			}
			else {
				
				/* decipher */
				try {
					
					/* read data chunk */
					byte[] encryptedBytes = new byte[networkBufferRemaining];
					networkBuffer.get(encryptedBytes);
					int n = inbound.cipher.update(encryptedBytes, 0, networkBufferRemaining, decryptedPayloadBytes, alreadyReadBytecount);
					alreadyReadBytecount += n;

				} catch (ShortBufferException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, KeyRotationFrameParsing.class, null, "Failed to decipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
			}	
		}

		return MOVE_TO_NEXT_ACTION;

		/* </header> */
	}

	
	private void onDecryptedBody(StdS3lInbound inbound) 
			throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {

		/* key index retrieval */
		keyIndex = S3lUtilities.readUInt63(decryptedPayloadBytes, 0);
		
		SecretKey secretKey = CypherUtilities.fromKeyBytes(decryptedPayloadBytes, 8, keyLength);
		
		inbound.setNewKey(keyIndex, secretKey);
	}


	@Override
	public Parsing getNextAction() {
		return new SwitchFrameParsing();
	}
	
	
	public int getProperties() {
		return props;
	}

}
