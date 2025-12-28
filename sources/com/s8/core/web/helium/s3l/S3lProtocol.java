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
	
	

	public static final String KEY_ENCRYPTION_ALGO = "AESWrap";
	
	public static final String DATA_ENCRYPTION_ALGO = "AES/GCM/NoPadding";
	
	

	public final static int KEY_ROTATION_HEADER_LENGTH = 2 + 4 + S3lProtocol.GCM_IV_BYTES_LENGTH;
	
	public final static int DATA_CHUNK_HEADER_LENGTH = 2 + 4 + S3lProtocol.GCM_IV_BYTES_LENGTH;
	

	public final static int DATA_CHUNK_FRAME_TYPE_CODE = 0x27;
	

	public final static int KEY_ROTATION_FRAME_TYPE_CODE = 0x31;

	
	
	/**
	 * 12 bytes
	 */

	public static final int DATA_CHUNK_SIZE_BYTES_LENGTH = 4;
	
	public static final int DATA_CHUNK_PROPERTIES = 2;
	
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
	 * Total overhead for data chunk frames
	 */
	public static final int DATA_CHUNK_BASE_OVERHEAD = 
			1 + 
			DATA_CHUNK_SIZE_BYTES_LENGTH + 
			GCM_IV_BYTES_LENGTH + 
			GCM_TAG_BYTES_LENGTH;
	

	
	/**
	 * 
	 */
	public static final int DEFAULT_CHUNK_SIZE = 16384;
	

	/**
	 * 
	 * Theoretically : MIN_NETWORK_BUFFER_CAPACITY = 2* (BASE_OVERHEAD + KEY_VALUE_BYTES_LENGTH); = 138
	 * 
	 */
	public static final int DEFAULT_NETWORK_BUFFER_CAPACITY = 16777216;
	

	/**
	 * [0x1000000]
	 */
	public static final int DEFAULT_APPLICATION_BUFFER_CAPACITY = 16777216;
	
	
	
	/* <utilities> */
	
	
	/* </utilities> */
	
	

}
