package com.s8.core.web.helium.http2.std.out;


import static com.s8.core.web.helium.http2.std.InternalMessage.OK;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import com.s8.core.web.helium.http2.HTTP2_Protocol;
import com.s8.core.web.helium.http2.std.HTTP2_Error;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;
import static com.s8.api.log.S8LogEntryNature.WARNING;

/**
 * What is counted against the flow-control window?
 * Yes / No,
 * Explanation 
 * <ul>
 * <li><b>Payload of DATA frames</b> : Yes, Only thing that actually consumes window space 
 * <li><b>Length field in DATA frame header (9 bytes) </b> : No, Frame header is not counted 
 * <li><b>"HEADERS, CONTINUATION, PUSH_PROMISE frames"</b> : No, Complete frames (header + payload) are exempt "
 * <li><b>All other control frames (SETTINGS, PING, WINDOW_UPDATE, RST_STREAM, GOAWAY, etc.)" </b> : No, Not subject to flow control at all 
 * <li><b>Padding bytes inside DATA frames </b> : Yes,Counted as part of the DATA payload 
 * <li><b>Connection-level window</b> : Yes,Every DATA frame payload counts against both stream and connection window
 * </ul>
 * 
 */
public class OutboundFlowControlHandler {

	public final static String MESSAGE_PREFIX = "\t[HTTP2 Outbound Flow Control]";

	public final int streamIdentifier;

	private long windowSize = 0;

	private boolean isVerbose;

	public OutboundFlowControlHandler(int streamIdentifier, int intialWindowSize, boolean isVerbose) {
		super();
		this.streamIdentifier = streamIdentifier;
		this.setInitialWindowSize(intialWindowSize);
		this.isVerbose = isVerbose;
	}


	private void setInitialWindowSize(long size) {

		this.windowSize = size;

		
	}


	public int updateWindowSize(long increment) {

		this.windowSize += increment;

		/* check increment */
		if(windowSize > HTTP2_Protocol.MAX_WINDOW_SIZE_INCREMENT) {
			if(isVerbose){
				System.out.println(MESSAGE_PREFIX + " WINDOWS_SIZE increment = " + windowSize + 
						" exceeds the MAX_WINDOW_SIZE_INCREMENT (2^31-1) limit.");
				LOG.record(WARNING, OutboundFlowControlHandler.class, null, "HTTP2 Outbound Flow Control",
						"WINDOWS_SIZE increment = " + windowSize + " exceeds the MAX_WINDOW_SIZE_INCREMENT (2^31-1) limit.");
			}
			return THROW_ERROR | (HTTP2_Error.FLOW_CONTROL_ERROR << 8); 
		}
		

		if(isVerbose) {
			System.out.println(MESSAGE_PREFIX + " Updated WINDOWS_SIZE : " + windowSize);
			LOG.record(DEBUG, OutboundFlowControlHandler.class, null, "HTTP2 Outbound Flow Control", "Updated WINDOWS_SIZE : " + windowSize);
		}
		return OK;
	}


	public boolean isSendingAllowed(int pendingBytecount) {
		
		return pendingBytecount <= windowSize;
	}

	
	public void onSent(int bytecount) {
		
		
		windowSize -= bytecount;
		/* temporary underprovisioned window is tolerated */	
		//isAllowed = gauge < stopThreshold;
	}


	public long getWindowSize() {
		return windowSize;
	}

}
