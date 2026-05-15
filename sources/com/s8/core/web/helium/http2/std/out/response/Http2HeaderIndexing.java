package com.s8.core.web.helium.http2.std.out.response;


/**
 * the type of refresh behavior of headers.
 * 
 * @author pierreconvert
 *
 */
public enum Http2HeaderIndexing {
	
	
	

	/**
	 * 2. Literal Header Field with Indexing (Incremental Indexing).
	 * This adds the header to the decoded list and inserts it into the dynamic table (for future indexing).
	 */
	FULL,
	
	
	/**
	 * 2. Literal Header Field with Indexing (Incremental Indexing).
	 * This adds the header to the decoded list and inserts it into the dynamic table (for future indexing).
	 */
	NAME,
	
	
	/**
	 * Literal header name
	 */
	NOT,
	
	
	/**
	 * Signals secret header and prevent indexing on the other side
	 */
	NEVER;

}
