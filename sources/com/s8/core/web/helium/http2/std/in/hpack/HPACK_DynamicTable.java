package com.s8.core.web.helium.http2.std.in.hpack;

import java.io.IOException;

import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;

/**
 * <p>
 * SETTINGS_HEADER_TABLE_SIZE (0x1): Allows the sender to inform the remote
 * endpoint of the maximum size of the header compression table used to decode
 * header blocks, in octets. The encoder can select any size equal to or less
 * than this value by using signaling specific to the header compression format
 * inside a header block (see [COMPRESSION]). The initial value is 4,096 octets.
 * </p>
 * <p>
 *  Indices strictly greater than the sum of the lengths of both tables
   MUST be treated as a decoding error.

   For a static table size of s and a dynamic table size of k, the
   following diagram shows the entire valid index address space.
   </p>
 * <pre>
 *

           <----------  Index Address Space ---------->
           <-- Static  Table -->  <-- Dynamic Table -->
           +---+-----------+---+  +---+-----------+---+
           | 1 |    ...    | s |  |s+1|    ...    |s+k|
           +---+-----------+---+  +---+-----------+---+
                                  ^                   |
                                  |                   V
                           Insertion Point      Dropping Point

                       Figure 1: Index Address Space
 * 
 * </pre>
 * 
 * @author pc
 *
 */
public class HPACK_DynamicTable {


	/**
	 * Upper bound for the size of the table: what this endpoint has announced in
	 * SETTINGS_HEADER_TABLE_SIZE (or the default of the RFC). The peer chooses any
	 * size up to this bound, never above.
	 */
	private final int sizeLimit;


	/**
	 * current maximum size for the dynamicTable
	 */
	private int maximumSize;


	/**
	 * Size of the table, according to RFC 7541 (HPACK)/4.1: sum of the sizes of the
	 * entries, see {@link Http2RequestHeader#getSize()}
	 */
	private int size = 0;


	/**
	 * Entries, newest first. Evicted entries are really removed: nothing but the
	 * entries counted in <code>size</code> can be reached or retained.
	 */
	private final CircularList entries = new CircularList();


	/**
	 * 
	 * @param sizeLimit
	 */
	public HPACK_DynamicTable(int sizeLimit) {
		super();
		this.sizeLimit = sizeLimit;
		this.maximumSize = sizeLimit;
	}


	/**
	 * 
	 * @param index 0 is the newest entry
	 * @return the header
	 * @throws IOException if there is no such entry (MUST be treated as a decoding error)
	 */
	public Http2RequestHeader get(int index) throws IOException {
		if(index < 0 || index >= entries.length) {
			throw new IOException("[HPACK_DynamicTable] no entry for index "+index);
		}
		return entries.get(index);
	}


	/**
	 * RFC 7541/4.4: entries are evicted until the new one fits. An entry larger than
	 * the maximum size empties the table, and is not an error.
	 * 
	 * @param header
	 */
	public void addHeader(Http2RequestHeader header) {
		int headerSize = header.getSize();
		evict(maximumSize - headerSize);
		if(headerSize <= maximumSize) {
			entries.addFirst(header);
			size += headerSize;
		}
	}


	/**
	 * RFC 7541/6.3: the new maximum size MUST be lower than or equal to the limit
	 * determined by the protocol using HPACK. A value that exceeds this limit MUST be
	 * treated as a decoding error.
	 * 
	 * @param newMaximumSize
	 * @throws IOException
	 */
	public void resize(int newMaximumSize) throws IOException {
		if(newMaximumSize < 0 || newMaximumSize > sizeLimit) {
			throw new IOException("[HPACK_DynamicTable] table size update to "+newMaximumSize+" exceeds the limit of "+sizeLimit);
		}
		maximumSize = newMaximumSize;
		evict(maximumSize);
	}


	private void evict(int targetSize) {
		while(size > targetSize && entries.length > 0) {
			size -= entries.removeLast().getSize();
		}
	}


	/**
	 * Circular buffer with access by index
	 */
	private static class CircularList {

		private Http2RequestHeader[] array = new Http2RequestHeader[32];

		/** position of the newest entry */
		private int head = 0;

		private int length = 0;


		Http2RequestHeader get(int index) {
			return array[(head + index) % array.length];
		}

		void addFirst(Http2RequestHeader header) {
			if(length == array.length) {
				Http2RequestHeader[] extended = new Http2RequestHeader[2 * length];
				for(int i = 0; i < length; i++) { extended[i] = get(i); }
				array = extended;
				head = 0;
			}
			head = (head + array.length - 1) % array.length;
			array[head] = header;
			length++;
		}

		Http2RequestHeader removeLast() {
			int i = (head + length - 1) % array.length;
			Http2RequestHeader header = array[i];
			array[i] = null;
			length--;
			return header;
		}
	}

}
