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

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;



/**
 * 
 * 
 * S3l = Symmetric Secure Socket Layer
 * 
 *  Switch:
 * +--------+--------------+
 * | type   | properties   |
 * +--------+--------------+
 * 
 * 
 * 
 * then,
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
public class DataChunkFrameComposing implements Composing {



	private boolean isSwitchWritten = false;

	private boolean isHeaderWritten = false;


	private byte[] prolog;

	private int props;

	private int payloadSize;


	private int toBeConsumedBytecount;

	private int sentBytecount = 0;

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
	public int compose(StdS3lOutbound outbound, ByteBuffer networkBuffer) throws IOException {

		
		/* <switch> */
		if(!isSwitchWritten) {

			if(networkBuffer.remaining() < 2) { return SEND_NETWORK_BYTES; }

			/* choose next frame type */
			int typeCode = S3lProtocol.DATA_CHUNK_FRAME_TYPE_CODE;
			networkBuffer.put((byte) typeCode);

			/* send properties */
			int properties = 0;
			networkBuffer.put((byte) properties);

			isSwitchWritten = true;
		}
		/* </switch> */


		/* <header> */
		if(!isHeaderWritten) {

			int networkBufferRemaining = networkBuffer.remaining();
			if(networkBufferRemaining < S3lProtocol.DATA_CHUNK_HEADER_LENGTH) { return STOP | SEND_NETWORK_BYTES; }

			ByteBuffer inputBuffer = outbound.s3lBuffer;


			/* properties field is not currently used */
			props = 0;


			/* compute payload size */
			if(inputBuffer.remaining() > S3lProtocol.DEFAULT_CHUNK_SIZE) { 
				payloadSize = S3lProtocol.DEFAULT_CHUNK_SIZE; 
			}
			else {
				/* Try just once to retrieve more bytes from application to have constant size chunks */
				outbound.drainApplicationBytes();
				int n = inputBuffer.remaining();
				if(n > S3lProtocol.DEFAULT_CHUNK_SIZE) { 
					payloadSize = S3lProtocol.DEFAULT_CHUNK_SIZE; 
				}
				else {
					payloadSize = n;
				}
			}

			/* send prolog */
			prolog = new byte[6];
			prolog[0] = (byte) props;

			S3lUtilities.writeUInt31(payloadSize, prolog, 2);

			networkBuffer.put(prolog);


			/*
			keyIndex = networkBuffer.getLong();


			if(keyIndex != inbound.currentKeyIndex) {
				inbound.currentKeyIndex = keyIndex;
				inbound.currentKey = inbound.secretKeys.get(keyIndex);	
			}
			 */



			/* set the objective */
			toBeConsumedBytecount = payloadSize;

			/* resize output buffer if necessary to maintain proper drain */
			//outbound.resizeS3lBuffer(toBeProducedBytecount);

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
				cipher.updateAAD(prolog);
				cipher.updateAAD(iv);

			}
			catch (InvalidKeyException | InvalidAlgorithmParameterException e) {
				e.printStackTrace();
				LOG.record(EXCEPTION, DataChunkFrameComposing.class, null, "Failed to set initialization vector", LOG.format(e));
				throw new IOException("Failed to set initialization vector, due to : "+e.getMessage());
			}

			isHeaderWritten = true;
		}
		/* </header> */

		
		/* <payload> */
		if(payloadMode != PayloadState.COMPLETED) {
			int networkBufferRemaining = networkBuffer.remaining();
			int applicationBufferRemaining = outbound.s3lBuffer.remaining();

			if(payloadMode == PayloadState.UNTOUCHED) { payloadMode = PayloadState.IN_PROGRESS; }

			ByteBuffer inputBuffer = outbound.s3lBuffer;

			/* we can read straight all bytes waiting to be consumed */


			if(toBeConsumedBytecount <= applicationBufferRemaining) {


				int n = outbound.cipher.getOutputSize(toBeConsumedBytecount);

				if(n > networkBufferRemaining) { 	
					/* not enough space. Since appropriate capacity sizing has already been done, only option left is to drain bytes from output buffer */
					return STOP | SEND_NETWORK_BYTES;
				}

				/* cipher */
				try {

					/* set limit for reading only the data chunk */
					int p = inputBuffer.position();
					int applicationBufferLimit = inputBuffer.limit();
					inputBuffer.limit(p + toBeConsumedBytecount);

					/* read data chunk */
					outbound.cipher.doFinal(inputBuffer, networkBuffer);

					/* restore limit */
					inputBuffer.limit(applicationBufferLimit);

					/* compute the number of bytes consumed from the networkBuffer */
					int postOpPosition = networkBuffer.position();
					int nb = postOpPosition - p;

					sentBytecount += nb;
					toBeConsumedBytecount -= nb;


				} catch (ShortBufferException | IllegalBlockSizeException | BadPaddingException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, DataChunkFrameComposing.class, null, "Failed to cipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}

				payloadMode = PayloadState.COMPLETED;
			}
			else { // toBeConsumedBytecount > applicationBufferRemaining


				int n = outbound.cipher.getOutputSize(applicationBufferRemaining);

				if(n > networkBufferRemaining) { 
					/* not enough space. Since appropriate capacity sizing has already been done, only option left is to drain bytes from output buffer */
					return STOP | SEND_NETWORK_BYTES;
				}

				/* decipher */
				try {
					int p = networkBuffer.position();
					/* read data chunk */
					outbound.cipher.update(inputBuffer, networkBuffer);

					int postOpPosition = networkBuffer.position();
					int nb = postOpPosition - p;

					sentBytecount += nb;
					toBeConsumedBytecount -= nb;

				} catch (ShortBufferException e) {
					e.printStackTrace();
					LOG.record(EXCEPTION, DataChunkFrameComposing.class, null, "Failed to cipher", LOG.format(e));
					throw new IOException("Failed to decipher, due to : "+e.getMessage());
				}
				payloadMode = PayloadState.IN_PROGRESS;
			}	
		}
		/* </payload> */

		return (payloadMode == PayloadState.COMPLETED ? MOVE_TO_NEXT_ACTION : (STOP | WAIT_APPLICATION_BYTES)) | (sentBytecount > 0 ? SEND_NETWORK_BYTES : 0);

	}



	@Override
	public Composing getNextAction() {
		return new SwitchFrameComposing();
	}


	public int getProps() {
		return props;
	}
}
