package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.ShortBufferException;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.S3lUtilities;



/**
 * 
 * 
 * 
 * 
 * S3l = Symmetric Secure Socket Layer
 * 
 * +------------+---------+----------------+-------------------------+------------------+
 * | properties | length  | 12-byte nonce  | ciphertext (any length) | 16-byte tag      |
 * +------------+---------+----------------+-------------------------+------------------+
 * ↑                                                   ↑                         ↑
 * position 0                                          after nonce               end of message
 * 
 * Frame: [IV]
 * IV (initialization vector) : GCM_IV_LENGTH = 12; // 96-bit IV (recommended)
 * 
 * 
 * 
 */
public class DataChunkFrameParsing implements Parsing {



	public final static int HEADER_LENGTH = 2 + 4 + S3lProtocol.GCM_IV_BYTES_LENGTH;

	private boolean isHeaderRead = false;
	
	
	private byte[] prolog;
	
	private int props;

	private int payloadSize;
	
	private byte[] iv;
	
	
	private int toBeConsumedBytecount;
	
	private int receivedBytecount = 0;

	private PayloadState payloadMode = PayloadState.UNTOUCHED;

	


	/**
	 * 
	 * @param networkBuffer
	 * @return true if parsing is completed
	 * @throws IOException
	 * @throws InvalidKeyException
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchPaddingException
	 * @throws InvalidAlgorithmParameterException
	 * @throws ShortBufferException
	 * @throws IllegalBlockSizeException
	 * @throws BadPaddingException
	 */
	@Override
	public int parse(StdS3lInbound inbound, ByteBuffer networkBuffer) throws IOException {
		int networkBufferRemaining = networkBuffer.remaining();
		
		
		if(!isHeaderRead) {

			if(networkBufferRemaining < HEADER_LENGTH) { return STOP_AND_RECEIVE_NETWORK_BYTES; }
			
			/* properties */
			prolog = new byte[6];
			networkBuffer.get(prolog);
			
			props = prolog[0];
			
			/*
			keyIndex = networkBuffer.getLong();
			
			
			if(keyIndex != inbound.currentKeyIndex) {
				inbound.currentKeyIndex = keyIndex;
				inbound.currentKey = inbound.secretKeys.get(keyIndex);	
			}
			*/
			payloadSize = S3lUtilities.readUInt31(prolog, 2);
			
			
			/* <initialization vector> (NOT optional) */
			iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
			networkBuffer.get(iv);
			/* </initialization vector> */

			Cipher cipher = inbound.dataCipher;
			
			try {
				
				GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
				cipher.init(Cipher.DECRYPT_MODE, inbound.currentKey, spec);
				
				/* authenticity checks */
				cipher.updateAAD(prolog);
				cipher.updateAAD(iv);
				
			}
			catch (InvalidKeyException | InvalidAlgorithmParameterException e) {
				e.printStackTrace();
				throw new IOException("Failed to set initialization vector, due to : "+e.getMessage());
			}
			
			isHeaderRead = true;
		}
		
		

		networkBufferRemaining = networkBuffer.remaining();
		if(payloadMode != PayloadState.COMPLETED) {
			
			if(payloadMode == PayloadState.UNTOUCHED) {
				toBeConsumedBytecount = payloadSize + S3lProtocol.GCM_TAG_BYTES_LENGTH;
				payloadMode = PayloadState.IN_PROGRESS;
			}

			ByteBuffer outputBuffer = inbound.s3lBuffer;
			
			
			if(toBeConsumedBytecount < networkBufferRemaining) {
				
				
				
				/* switch outputBuffer to WRITE mode */
				outputBuffer.flip();

				int n = inbound.dataCipher.getOutputSize(toBeConsumedBytecount);
				
				if(n > outputBuffer.remaining()) { 
					/* not enough space */
					return STOP_AND_RECEIVE_NETWORK_BYTES | (receivedBytecount > 0 ? HAS_RECEIVED_PAYLOAD : 0);
				}
								
				/* decipher */
				try {
					
					/* set limit for reading only the data chunck */
					int p = networkBuffer.position();
					int networkBufferLimit = networkBuffer.limit();
					networkBuffer.limit(p + toBeConsumedBytecount);
					
					/* read data chunk */
					receivedBytecount += inbound.dataCipher.doFinal(networkBuffer, outputBuffer);
					
					/* restore limit */
					networkBuffer.limit(networkBufferLimit);

				} catch (ShortBufferException | IllegalBlockSizeException | BadPaddingException e) {
					e.printStackTrace();
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				
				/* switch outputBuffer back to READ mode */
				outputBuffer.flip();

				payloadMode = PayloadState.COMPLETED;
			}
			else {
				

				int n = inbound.dataCipher.getOutputSize(toBeConsumedBytecount);
				
				/* switch outputBuffer to WRITE mode */
				outputBuffer.flip();
				
				if(n > outputBuffer.remaining()) { 
					/* not enough space */
					return STOP_AND_RECEIVE_NETWORK_BYTES | (receivedBytecount > 0 ? HAS_RECEIVED_PAYLOAD : 0);
				}
				
				/* decipher */
				try {
					
					/* read data chunk */
					int nb = inbound.dataCipher.update(networkBuffer, outputBuffer);
					
					receivedBytecount += nb;
					toBeConsumedBytecount -= nb;

				} catch (ShortBufferException e) {
					e.printStackTrace();
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				
				/* switch outputBuffer back to READ mode */
				outputBuffer.flip();
			}	
		}
		
		return MOVE_TO_NEXT_ACTION | (receivedBytecount > 0 ? HAS_RECEIVED_PAYLOAD : 0);

		/* </header> */
	}



	@Override
	public Parsing getNextAction() {
		return new FrameHeaderParsing();
	}

	
	public int getProps() {
		return props;
	}
}
