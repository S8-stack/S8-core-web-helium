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
import javax.crypto.ShortBufferException;
import javax.crypto.spec.GCMParameterSpec;

import com.s8.core.web.helium.s3l.S3lProtocol;
import com.s8.core.web.helium.s3l.S3lUtilities;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;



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

			if(networkBufferRemaining < S3lProtocol.DATA_CHUNK_HEADER_LENGTH) { return STOP | RECEIVE_NETWORK_BYTES; }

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
			if(payloadSize > S3lProtocol.MAX_CHUNK_SIZE) {
				throw new IOException("Chunk too large: "+payloadSize);
			}

			/* set the objective */
			toBeConsumedBytecount = payloadSize + S3lProtocol.GCM_TAG_BYTES_LENGTH;


			/* <initialization vector> (NOT optional) */
			iv = new byte[S3lProtocol.GCM_IV_BYTES_LENGTH];
			networkBuffer.get(iv);
			/* </initialization vector> */

			Cipher cipher = inbound.cipher;

			try {

				GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
				cipher.init(Cipher.DECRYPT_MODE, inbound.currentKey, spec);

				/* authenticity checks */
				cipher.updateAAD(prolog);
				cipher.updateAAD(iv);

			}
			catch (InvalidKeyException | InvalidAlgorithmParameterException e) {
				e.printStackTrace();
				LOG.record(EXCEPTION, DataChunkFrameParsing.class, null, "Failed to set initialization vector", LOG.format(e));
				throw new IOException("Failed to set initialization vector, due to : "+e.getMessage());
			}


			/* once cipher is initialized, resize output buffer if necessary to maintain proper drain */
			inbound.resizeS3lBuffer(toBeConsumedBytecount);

			isHeaderRead = true;
		}



		networkBufferRemaining = networkBuffer.remaining();
		if(payloadMode != PayloadState.COMPLETED) {

			if(payloadMode == PayloadState.UNTOUCHED) { payloadMode = PayloadState.IN_PROGRESS; }

			ByteBuffer outputBuffer = inbound.s3lBuffer;

			/* we can read straight all bytes waiting to be consumed */
			if(toBeConsumedBytecount <= networkBufferRemaining) {


				int n = inbound.cipher.getOutputSize(toBeConsumedBytecount);

				if(n > outputBuffer.remaining()) { 	
					/* not enough space. Since appropriate capacity sizing has already been done, only option left is to drain bytes from output buffer */
					return STOP | RECEIVE_NETWORK_BYTES | (receivedBytecount > 0 ? HAS_RECEIVED_PAYLOAD : 0);
				}

				/* decipher */
				try {

					/* set limit for reading only the data chunk */
					int p = networkBuffer.position();
					int networkBufferLimit = networkBuffer.limit();
					networkBuffer.limit(p + toBeConsumedBytecount);

					/* read data chunk */
					inbound.cipher.doFinal(networkBuffer, outputBuffer);
					int postOpPosition = networkBuffer.position();
					int nb = postOpPosition - p;
					receivedBytecount += nb;
					toBeConsumedBytecount -= nb;

					/* restore limit */
					networkBuffer.limit(networkBufferLimit);

				} catch (ShortBufferException | IllegalBlockSizeException | BadPaddingException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, DataChunkFrameParsing.class, null, "Failed to decipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}

				payloadMode = PayloadState.COMPLETED;
			}
			else { // toBeConsumedBytecount > networkBufferRemaining


				int n = inbound.cipher.getOutputSize(toBeConsumedBytecount);

				if(n > outputBuffer.remaining()) { 

					/* not enough space */
					return STOP | RECEIVE_NETWORK_BYTES | (receivedBytecount > 0 ? HAS_RECEIVED_PAYLOAD : 0);
				}

				/* decipher */
				try {

					/* read data chunk */
					int p = networkBuffer.position();
					
					inbound.cipher.update(networkBuffer, outputBuffer);
					
					int postOpPosition = networkBuffer.position();
					int nb = postOpPosition - p;
					
					receivedBytecount += nb;
					toBeConsumedBytecount -= nb;

				} catch (ShortBufferException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, DataChunkFrameParsing.class, null, "Failed to decipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				payloadMode = PayloadState.IN_PROGRESS;
			}	
		}

		return (payloadMode == PayloadState.COMPLETED ? MOVE_TO_NEXT_ACTION : (STOP | RECEIVE_NETWORK_BYTES)) 
				| (receivedBytecount > 0 ? HAS_RECEIVED_PAYLOAD : 0);

		/* </header> */
	}



	@Override
	public Parsing getNextAction() {
		return new SwitchFrameParsing();
	}


	public int getProps() {
		return props;
	}
}
