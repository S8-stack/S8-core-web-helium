package com.s8.core.web.helium.s3l;

/**
 * 
 * 
 * 
 * 
 * 
 * S3l = Symmetric Secure Socket Layer
 * 
 * +--------+--------+------------+----------------+-------------------------+------------------+
 * | header | key-id | key-value  | 12-byte nonce  | ciphertext (any length) | 16-byte tag      |
 * +--------+--------+------------+----------------+-------------------------+------------------+
 * ↑                                  ↑                         ↑
 * position 0                         after nonce               end of message
 * 
 * Frame: [IV]
 * IV (initialization vector) : GCM_IV_LENGTH = 12; // 96-bit IV (recommended)
 * 
 * 
 * 
 * 
 */
public class S3lProtocol {
	
	

	public static final String ALGO = "AES/GCM/NoPadding";
	
	
	/**
	 * 12 bytes
	 */
	public static final int GCM_IV_BYTES_LENGTH = 12; // 96-bit IV (recommended)
	
	
	/**
	 * 16 bytes
	 */
	public static final int GCM_TAG_BYTES_LENGTH = 16; // 128-bit auth tag

	public static final int GCM_TAG_BITS_LENGTH = 128; // 128-bit auth tag
	
	
	
	/* <header-section> */
	
	
	
	public static final int HAS_NEW_KEY_MASK = 0b00000001; // bit 0
	
	/* </header-section> */
	

	public static final int KEY_ID_BYTES_LENGTH = 8;
	
	public static final int KEY_VALUE_BYTES_LENGTH = 32;
	
	public static final int KEY_OVERHEAD = KEY_ID_BYTES_LENGTH + KEY_VALUE_BYTES_LENGTH;
	

	/**
	 * Total overhead length
	 */
	public static final int BASE_OVERHEAD = 1 + KEY_ID_BYTES_LENGTH + GCM_IV_BYTES_LENGTH + GCM_TAG_BYTES_LENGTH;

	
	
	/* <utilities> */
	
	
	/* </utilities> */
	
	

}
