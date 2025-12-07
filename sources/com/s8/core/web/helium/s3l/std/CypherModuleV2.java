package com.s8.core.web.helium.s3l.std;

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

/**
 * 
 */
public class CypherModuleV2 {


	/**
	 * 
	 * @return
	 * @throws NoSuchPaddingException 
	 * @throws NoSuchAlgorithmException
	 */
	public final static CypherModuleV2 create() throws NoSuchAlgorithmException, NoSuchPaddingException {
		// Option 1 – simplest, zero dependency (JDK built-in)

		byte[] key256 = new byte[32];
		try {
			SecureRandom rng = SecureRandom.getInstanceStrong();  // uses /dev/urandom or CryptGenRandom
			rng.nextBytes(key256);                 
		} catch (NoSuchAlgorithmException e) {
			e.printStackTrace();
		}   


		SecretKey aesKey = new SecretKeySpec(key256, "AES");
		
		return new CypherModuleV2(aesKey);
	}
	
	
	/**
	 * 
	 * @return
	 * @throws NoSuchPaddingException 
	 * @throws NoSuchAlgorithmException
	 * @throws InvalidKeyException 
	 */
	public final static SecretKey fromKeyBytes(byte[] keyBytes) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException {
		// Option 1 – simplest, zero dependency (JDK built-in)

		if(keyBytes == null) {
			throw new InvalidKeyException("[CypherModule] Key must be non null");
		}
		
		if(keyBytes.length != S3lProtocol.KEY_VALUE_BYTES_LENGTH) {
			throw new InvalidKeyException("[CypherModule] Key must have a valid bytes length : " + S3lProtocol.KEY_VALUE_BYTES_LENGTH+ " instead of "+keyBytes.length);
		}
		byte[] key256 = keyBytes;
		return new SecretKeySpec(key256, "AES");
	}
	
	
	
	

	private final SecretKey key;

	
	private Cipher cipher;

	public CypherModuleV2(SecretKey key) throws NoSuchAlgorithmException, NoSuchPaddingException {
		cipher = Cipher.getInstance(S3lProtocol.ALGO);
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
