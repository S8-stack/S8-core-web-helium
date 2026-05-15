package com.s8.core.web.helium.http2.std.out.hpack;

import com.s8.core.web.helium.http2.std.out.response.Http2ResponseHeader;

/**
 * RFC 7541 (HPACK)/4.1
 * <p>
 * The size of an entry is the sum of its name's length in octets (as 
 * defined in Section 5.2), its value's length in octets, and 32.
 * </p>
 * <p>
 * The size of an entry is calculated using the length of its name and 
 * value without any Huffman encoding applied.
 * </p>
 * <p>
 * Note: The additional 32 octets account for an estimated overhead 
 * associated with an entry.  For example, an entry structure using 
 * two 64-bit pointers to reference the name and the value of the 
 * entry and two 64-bit integers for counting the number of 
 * references to the name and value would have 32 octets of overhead.
 * </p>
 * 
 */
public class Entry {

	public final boolean isStatic;
	
	/**
	 * 
	 */
	public final int position;
	
	public final Http2ResponseHeader header;

	public final int size;
	
	public boolean hasBeenDropped = false;	
	
	public Entry(int position, boolean isStatic, Http2ResponseHeader header, int size) {
		super();
		this.position = position;
		this.isStatic = isStatic;
		this.header = header;
		this.size = size;
	}
}