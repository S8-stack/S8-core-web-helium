package com.s8.core.web.helium.http2.std.out;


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
public class OutboundFlowControl {

	private final long MIN_THRESHOLD = 1024;

	public final int streamIdentifier;
	
	private long windowSize = 0;

	private long stopThreshold;

	private boolean isAllowed;

	private long gauge = 0;

	private boolean isVerbose;

	public OutboundFlowControl(int streamIdentifier, int intialWindowSize, boolean isVerbose) {
		super();
		this.streamIdentifier = streamIdentifier;
		this.setInitialWindowSize(intialWindowSize);
		this.isVerbose = isVerbose;
	}
	
	
	private void setInitialWindowSize(long size) {

		this.windowSize = size;

		/* actually stop at 95% of flow control */
		this.stopThreshold = (long) (0.98 * windowSize);
		/* no zero condition */
		if(stopThreshold < MIN_THRESHOLD && MIN_THRESHOLD < windowSize) { stopThreshold = MIN_THRESHOLD; }

		isAllowed = gauge < stopThreshold;
	}


	public void updateWindowSize(long windowSizeIncrement) {
		

		this.windowSize += windowSizeIncrement;

		/* actually stop at 95% of flow control */
		this.stopThreshold = (long) (0.98 * windowSize);
		/* no zero condition */
		if(stopThreshold < MIN_THRESHOLD && MIN_THRESHOLD < windowSize) { stopThreshold = MIN_THRESHOLD; }

		isAllowed = gauge < stopThreshold;
		
		if(isVerbose) {
			System.out.println("\t[Http2 Flow Control] Updated WINDOWS_SIZE : " + String.format("%,d", stopThreshold));
		}
	}


	public void reportSending(int bytecount) {
		gauge += bytecount;
		isAllowed = gauge < stopThreshold;
	}

	public boolean isSendingAllowed() {
		return isAllowed;
	}

	public boolean isSendingAllowed(int pendingBytecount) {
		if(isVerbose) {
			double ratio = ((double) gauge) / ((double) stopThreshold);
			System.out.println("\t[Http2 Flow Control] stream-id=" + streamIdentifier + "consumption : " + 
			String.format("%,d", gauge) + "B / " + String.format("%,d", stopThreshold) + "B [" + String.format("%.2f", ratio * 100) + "%]");
		}
		return gauge + pendingBytecount  < stopThreshold;
	}

	public long getWindowSize() {
		return windowSize;
	}

}
