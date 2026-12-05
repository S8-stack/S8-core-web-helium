package com.s8.core.web.helium.http2.std.in;


import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_WINDOW_UPDATE;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;

/**
 *
 *
 * 
 * The rational is the following:
 * 
 * As a receiver (this is inbound here), I'm SUPPOSED to enforce window size.
 * Inbound is built in such a way that window size is not really a thing for us:
 * all buffers are running in cycle and we don't really see any point into
 * choking the traffic. At most, we might - yet we don't at this point- use
 * window size as an indication of the best buffer size.
 * 
 * The point is that the peer / other side is ASSUMING we are strictly enforcing
 * this window and will restrain from sending any further bytes when he
 * calculates that it reach the limit. So the whole point of the inbound flow
 * control is to re-credit the window size sufficiently fast to prevent any
 * halting of the flow, especially when we are aware of the fact that there is
 * no technical limitations steming from buffer size management.
 * 
 * So when
 * 
 * 
 */
public class InboundFlowControlHandler {
	

	/*
	 * The legal range for the increment to the flow-control window is 1 to
	 * 2^31-1 (2,147,483,647) octets.
	 */
	public final static int MAX_WINDOW_SIZE = 268435456;

	public final static String MESSAGE_PREFIX = "\t[HTTP2 Inbound Flow Control]";

	public final int streamIdentifier;
	
	private final boolean isVerbose;
	
	private volatile int capacityFactor = 64;
	
	private int maxReceivedPayloadBytecount = 1024;

	private int windowSize = 0;
	
	private Http2Outbound outbound;

	public InboundFlowControlHandler(int streamIdentifier, int intialWindowSize, boolean isVerbose) {
		super();
		this.streamIdentifier = streamIdentifier;
		this.setInitialWindowSize(intialWindowSize);
		this.isVerbose = isVerbose;
	}
	
	
	public void bindOutbound(Http2Outbound outbound) {
		this.outbound = outbound;
	}


	private void setInitialWindowSize(long size) {
		this.windowSize = (int) size;
	}


	public boolean isReceivingAllowed(int payloadLength) {
		return payloadLength < windowSize;
	}

	
	/**
	 * 
	 * @param bytecount
	 */
	public void onReceived(int bytecount) {
		
		/* update the window size */
		windowSize -= bytecount;
		
		/* update max */
		maxReceivedPayloadBytecount = Math.max(maxReceivedPayloadBytecount, bytecount);
		
		int targetWindowSize = Math.min(capacityFactor * maxReceivedPayloadBytecount, MAX_WINDOW_SIZE);
		
		
		if(windowSize < targetWindowSize / 2) {
			
			
			int increment = targetWindowSize - windowSize;
			
			/* ring a bell */
			outbound.pushOp(new SendFrame_WINDOW_UPDATE(outbound, streamIdentifier, increment));
			
			/* update the window size */
			windowSize += increment;
			
			if(isVerbose){
				System.out.println(MESSAGE_PREFIX + " issues a WINDOWS_SIZE increment of : " + increment);
				LOG.record(DEBUG, InboundFlowControlHandler.class, null, "HTTP2 Inbound Flow Control", "issues a WINDOWS_SIZE increment of : " + increment);
			}
		}
	}
	

}
