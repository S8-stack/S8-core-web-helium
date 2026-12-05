package com.s8.core.web.helium.s3l.std;

import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import com.s8.core.web.helium.s3l.S3lProtocol;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

/**
 * 
 */
public class CypherUtilities {


	/**
	 * 
	 * @return
	 * @throws NoSuchPaddingException 
	 * @throws NoSuchAlgorithmException
	 */
	public final static SecretKey createNewKey() throws NoSuchAlgorithmException, NoSuchPaddingException {
		// Option 1 – simplest, zero dependency (JDK built-in)

		byte[] key256 = new byte[32];
		try {
			SecureRandom rng = SecureRandom.getInstanceStrong();  // uses /dev/urandom or CryptGenRandom
			rng.nextBytes(key256);                 
		} catch (NoSuchAlgorithmException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, CypherUtilities.class, null, "Failed to get a strong SecureRandom instance", LOG.format(e));
		}   


		SecretKey aesKey = new SecretKeySpec(key256, "AES");

		return aesKey;
	}

	

	
	
	public static SecretKey readKey(ByteBuffer networkBuffer) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {
		byte[] keyValueBytes = new byte[S3lProtocol.KEY_VALUE_BYTES_LENGTH];
		networkBuffer.get(keyValueBytes);
		return CypherUtilities.fromKeyBytes(keyValueBytes);
	}
	
	public final static SecretKey fromKeyBytes(byte[] keyBytes) 
			throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {
		return fromKeyBytes(keyBytes, 0, keyBytes.length);
	}

	/**
	 * 
	 * @return
	 * @throws NoSuchPaddingException 
	 * @throws NoSuchAlgorithmException
	 * @throws InvalidKeyException 
	 */
	public final static SecretKey fromKeyBytes(byte[] keyBytes, int offset, int length) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {
		// Option 1 – simplest, zero dependency (JDK built-in)

		if(keyBytes == null) {
			throw new InvalidKeyException("[CypherModule] Key must be non null");
		}

		if(keyBytes.length != S3lProtocol.KEY_VALUE_BYTES_LENGTH) {
			throw new InvalidKeyException("[CypherModule] Key must have a valid bytes length : " + S3lProtocol.KEY_VALUE_BYTES_LENGTH+ " instead of "+keyBytes.length);
		}
		byte[] key256 = keyBytes;
		return new SecretKeySpec(key256, offset, length, "AES");
	}





	private final SecretKey key;


	private Cipher cipher;

	public CypherUtilities(SecretKey key) throws NoSuchAlgorithmException, NoSuchPaddingException {
		cipher = Cipher.getInstance(S3lProtocol.DATA_ENCRYPTION_ALGO);
		this.key = key;
	}


	/**
	 * 
	 * @param iv
	 * @throws InvalidKeyException
	 * @throws InvalidAlgorithmParameterException
	 */
	public void init(byte[] iv) throws InvalidKeyException, InvalidAlgorithmParameterException {
		GCMParameterSpec spec = new GCMParameterSpec(S3lProtocol.GCM_TAG_BITS_LENGTH, iv);
		cipher.init(Cipher.DECRYPT_MODE, key, spec);
	}


}
