package com.s8.core.web.helium.http2.std;


/**
 * Counts events over successive periods of {@link #PERIOD}. NOT thread safe (used
 * by the loop only).
 */
class EventRateLimiter {

	/** in milliseconds */
	public final static long PERIOD = 30000;

	private final int limit;

	private long start = System.nanoTime();

	private int count = 0;


	EventRateLimiter(int limit) {
		super();
		this.limit = limit;
	}


	/**
	 * @return false if this event is above the limit
	 */
	boolean accept() {
		long now = System.nanoTime();
		if(now - start > PERIOD * 1000000L) {
			start = now;
			count = 0;
		}
		count++;
		return count <= limit;
	}
}
