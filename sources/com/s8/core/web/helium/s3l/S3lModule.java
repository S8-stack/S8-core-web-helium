package com.s8.core.web.helium.s3l;

import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-GCM (Authenticated Encryption) – specifically AES/GCM/NoPadding with
 * 256-bit keys. It is widely regarded as the fastest secure symmetric cipher
 * available in the JDK, and it provides both confidentiality and integrity
 * (auth tag) in a single pass.
 * 
 */
public class S3lModule {

	private static final String ALGO = "AES/GCM/NoPadding";
	
	private static final int GCM_IV_LENGTH = 12; // 96-bit IV (recommended)
	
	private static final int GCM_TAG_LENGTH = 128; // 128-bit auth tag

	
	// Pre-generated or shared 256-bit key (must be kept secret!)
	private final SecretKey key;

	public S3lModule(byte[] keyBytes) {
		this.key = new SecretKeySpec(keyBytes, "AES");
	}
	

	// Encrypt byte[] → byte[] (prepends IV, appends tag)
	public byte[] encrypt(byte[] plaintext) throws Exception {
		byte[] iv = new byte[GCM_IV_LENGTH];
		new SecureRandom().nextBytes(iv);

		Cipher cipher = Cipher.getInstance(ALGO);
		GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
		cipher.init(Cipher.ENCRYPT_MODE, key, spec);

		byte[] ciphertext = cipher.doFinal(plaintext);

		// Prepend IV to ciphertext: IV (12) + ciphertext + tag (16) = total +28 bytes
		// overhead
		byte[] result = new byte[iv.length + ciphertext.length];
		System.arraycopy(iv, 0, result, 0, iv.length);
		System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);
		return result;
	}
	

	// Decrypt byte[] → byte[] (expects IV prepended)
	public byte[] decrypt(byte[] encryptedWithIv) throws Exception {
		if (encryptedWithIv.length < GCM_IV_LENGTH + 16) {
			throw new IllegalArgumentException("Invalid encrypted data");
		}

		byte[] iv = new byte[GCM_IV_LENGTH];
		System.arraycopy(encryptedWithIv, 0, iv, 0, iv.length);

		byte[] ciphertextAndTag = new byte[encryptedWithIv.length - iv.length];
		System.arraycopy(encryptedWithIv, iv.length, ciphertextAndTag, 0, ciphertextAndTag.length);

		Cipher cipher = Cipher.getInstance(ALGO);
		GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
		cipher.init(Cipher.DECRYPT_MODE, key, spec);

		return cipher.doFinal(ciphertextAndTag);
	}
}
