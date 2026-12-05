package com.s8.core.web.helium.http2.std.in;

import com.s8.core.web.helium.http2.settings.Http2ArchSettings;
import com.s8.core.web.helium.http2.std.HTTP2_Error;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;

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
public class InboundSettings extends Http2ArchSettings {


	public InboundSettings(boolean isVerbose) {
		super(isVerbose);
	}
	

	@Override
	public int setHeaderTableSize(int value) {
		if (value < 32) {
			return HTTP2_Error.PROTOCOL_ERROR;
		}
		if (isVerbose) {
			System.out.println("[HTTP2_Settings] HEADER_TABLE_SIZE is now set to " + value);
			LOG.record(DEBUG, InboundSettings.class, null, "HTTP2_Settings", "HEADER_TABLE_SIZE is now set to " + value);
		}
		headerTableSize = value;
		return HTTP2_Error.NO_ERROR;
	}


	@Override
	public int setEnablePush(int value) {
		if (value != 0 && value != 1) {
			return HTTP2_Error.PROTOCOL_ERROR;
		}
		if (isVerbose) {
			System.out.println("[HTTP2_Settings] ENABLE_PUSH is now set to " + value);
			LOG.record(DEBUG, InboundSettings.class, null, "HTTP2_Settings", "ENABLE_PUSH is now set to " + value);
		}
		enablePush = value;
		return HTTP2_Error.NO_ERROR;
	}

	
	@Override
	public int setMaxConcurrentStreams(int value) {
		if (value < 2 || value > 1024) {
			return HTTP2_Error.PROTOCOL_ERROR;
		}
		if (isVerbose) {
			System.out.println("[HTTP2_Settings] MAX_CONCURRENT_STREAMS is now set to " + value);
			LOG.record(DEBUG, InboundSettings.class, null, "HTTP2_Settings", "MAX_CONCURRENT_STREAMS is now set to " + value);
		}
		maxConcurrentStreams = value;
		return HTTP2_Error.NO_ERROR;
	}

	
	@Override
	public int setInitialWindowSize(int value) {

		/*
		 * Values above the maximum flow-control window size of 2^31-1 MUST be treated
		 * as a connection error (Section 5.4.1) of type FLOW_CONTROL_ERROR.
		 */
		if (value > 2147483647) { // 2^31-1
			return HTTP2_Error.FLOW_CONTROL_ERROR;
		}
		if (isVerbose) {
			System.out.println("[HTTP2_Settings] INITIAL_WINDOW_SIZE is now set to " + value);
			LOG.record(DEBUG, InboundSettings.class, null, "HTTP2_Settings", "INITIAL_WINDOW_SIZE is now set to " + value);
		}
		initialWindowSize = value;
		
		//this.flowControl.setInitialWindowSize(value);
		
		return HTTP2_Error.NO_ERROR;
	}

	
	@Override
	public int setMaxFrameSize(int value) {

		/*
		 * The value advertised by an endpoint MUST be between this initial value and
		 * the maximum allowed frame size (2^24-1 or 16,777,215 octets), inclusive.
		 * Values outside this range MUST be treated as a connection error (Section
		 * 5.4.1) of type PROTOCOL_ERROR.
		 */
		if (value < 16384 || value > 16777215) {
			return HTTP2_Error.PROTOCOL_ERROR;
		}
		if (isVerbose) {
			System.out.println("[HTTP2_Settings] MAX_FRAME_SIZE is now set to " + value);
			LOG.record(DEBUG, InboundSettings.class, null, "HTTP2_Settings", "MAX_FRAME_SIZE is now set to " + value);
		}
		maxFrameSize = value;
		return HTTP2_Error.NO_ERROR;
	}

	
	@Override
	public int setMaxHeaderListSize(int value) {
		if (isVerbose) {
			System.out.println("[HTTP2_Settings] MAX_HEADER_LIST_SIZE is now set to " + value);
			LOG.record(DEBUG, InboundSettings.class, null, "HTTP2_Settings", "MAX_HEADER_LIST_SIZE is now set to " + value);
		}
		maxHeaderListSize = value;
		return HTTP2_Error.NO_ERROR;
	}
	


}
