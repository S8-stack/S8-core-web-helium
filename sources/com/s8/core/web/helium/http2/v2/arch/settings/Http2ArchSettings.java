package com.s8.core.web.helium.http2.v2.arch.settings;

import com.s8.core.web.helium.http2.v2.HTTP2_Error;

/**
 * 
 * [RFC 7540 / 6.5.2. Defined SETTINGS Parameters]
 * <p>
 * The payload of a SETTINGS frame consists of zero or more parameters, each
 * consisting of an unsigned 16-bit setting identifier and an unsigned 32-bit
 * value.
 * </p>
 * 
 * @author pc
 *
 */
public abstract class Http2ArchSettings {

	public final static int HEADER_TABLE_SIZE_CODE = 0x1;
	
	
	
	/**
	 * <h1><b>HEADER_TABLE_SIZE</b> code: (0x1)</h1>
	 * <p>
	 * Allows the sender to inform the remote endpoint of the maximum size of the
	 * header compression table used to decode header blocks, in octets. The encoder
	 * can select any size equal to or less than this value by using signaling
	 * specific to the header compression format inside a header block (see
	 * [COMPRESSION]). The initial value is 4,096 octets.
	 * </p>
	 */
	protected int headerTableSize = 4096;

	
	public final static int ENABLE_PUSH_CODE = 0x2;
	
	
	/**
	 * <h1><b>ENABLE_PUSH</b> code: (0x2)</h1>
	 * <p>
	 * This setting can be used to disable server push (Section 8.2). An endpoint
	 * MUST NOT send a PUSH_PROMISE frame if it receives this parameter set to a
	 * value of 0. An endpoint that has both set this parameter to 0 and had it
	 * acknowledged MUST treat the receipt of a PUSH_PROMISE frame as a connection
	 * error (Section 5.4.1) of type PROTOCOL_ERROR. The initial value is 1, which
	 * indicates that server push is permitted. Any value other than 0 or 1 MUST be
	 * treated as a connection error (Section 5.4.1) of type PROTOCOL_ERROR.
	 * </p>
	 */
	protected int enablePush = 1;

	
	public final static int MAX_CONCURRENT_STREAMS_CODE = 0x3;
	/**
	 * <h1><b>MAX_CONCURRENT_STREAMS</b>, code: (0x3)</h1>
	 * <p>
	 * Indicates the maximum number of concurrent streams that the sender will
	 * allow. This limit is directional: it applies to the number of streams that
	 * the sender permits the receiver to create. Initially, there is no limit to
	 * this value. It is recommended that this value be no smaller than 100, so as
	 * to not unnecessarily limit parallelism. A value of 0 for
	 * SETTINGS_MAX_CONCURRENT_STREAMS SHOULD NOT be treated as special by
	 * endpoints. A zero value does prevent the creation of new streams; however,
	 * this can also happen for any limit that is exhausted with active streams.
	 * Servers SHOULD only set a zero value for short durations; if a server does
	 * not wish to accept requests, closing the connection is more appropriate.
	 * </p>
	 */
	protected int maxConcurrentStreams = 128;

	public final static int INITIAL_WINDOW_SIZE_CODE = 0x4;
	/**
	 * <h1><b>INITIAL_WINDOW_SIZE</b>, code: (0x4)</h1>
	 * <p>
	 * Indicates the sender’s initial window size (in octets) for stream-level flow
	 * control. The initial value is 2^16-1 (65,535) octets. This setting affects
	 * the window size of all streams (see Section 6.9.2).
	 * </p>
	 */
	protected int initialWindowSize = 65535;


	public final static int MAX_FRAME_SIZE_CODE = 0x5;
	/**
	 * <h1><b>MAX_FRAME_SIZE</b>, code: (0x5)</h1>
	 * <p>
	 * Indicates the size of the largest frame payload that the sender is willing to
	 * receive, in octets. The initial value is 2^14 (16,384) octets.
	 * </p>
	 */
	protected int maxFrameSize = 16384;

	
	public final static int MAX_HEADER_LIST_SIZE_CODE = 0x6;
	/**
	 * <h1><b>MAX_HEADER_LIST_SIZE</>, code: (0x6)</h1>
	 * <p>
	 * This advisory setting informs a peer of the maximum size of header list that
	 * the sender is prepared to accept, in octets. The value is based on the
	 * uncompressed size of header fields, including the length of the name and
	 * value in octets plus an overhead of 32 octets for each header field. For any
	 * given request, a lower limit than what is advertised MAY be enforced. The
	 * initial value of this setting is unlimited.
	 * </p>
	 * <p>
	 * Coder's edit: We don't like unlimited settings for protocol (security), so
	 * initial value intentionally set to quite low figure.
	 * </p>
	 */
	protected int maxHeaderListSize = 1024;


	protected boolean isVerbose;
	
	public Http2ArchSettings(boolean isVerbose) {
		super();
		this.isVerbose = isVerbose;
	}

	
	
	
	public int set(Http2SettingsEntry entry) {
		return set(entry.code, entry.value);
	}

	public int set(short code, int value) {

		switch (code) {

		case Http2ArchSettings.HEADER_TABLE_SIZE_CODE: return setHeaderTableSize(value);
		
		case Http2ArchSettings.ENABLE_PUSH_CODE: return setEnablePush(value);
			
		case Http2ArchSettings.MAX_CONCURRENT_STREAMS_CODE: return setMaxConcurrentStreams(value);
						
		case Http2ArchSettings.INITIAL_WINDOW_SIZE_CODE: return setInitialWindowSize(value);
			
		case Http2ArchSettings.MAX_FRAME_SIZE_CODE: return setMaxFrameSize(value);
			
		case Http2ArchSettings.MAX_HEADER_LIST_SIZE_CODE: return setMaxHeaderListSize(value);
			

		default:
			/*
			 * An endpoint that receives a SETTINGS frame with any unknown or unsupported
			 * identifier MUST ignore that setting.
			 */
			return HTTP2_Error.NO_ERROR;
		}
	}

	public int getHeaderTableSize() {
		return headerTableSize;
	}

	public abstract int setHeaderTableSize(int headerTableSize);

	public int getEnablePush() {
		return enablePush;
	}

	public abstract int setEnablePush(int enablePush);

	public int getMaxConcurrentStreams() {
		return maxConcurrentStreams;
	}

	public abstract int setMaxConcurrentStreams(int maxConcurrentStreams);

	public int getInitialWindowSize() {
		return initialWindowSize;
	}

	public abstract int setInitialWindowSize(int initialWindowSize);

	public int getMaxFrameSize() {
		return maxFrameSize;
	}

	public abstract int setMaxFrameSize(int maxFrameSize);

	public int getMaxHeaderListSize() {
		return maxHeaderListSize;
	}

	public abstract int setMaxHeaderListSize(int maxHeaderListSize);

	
	

}
