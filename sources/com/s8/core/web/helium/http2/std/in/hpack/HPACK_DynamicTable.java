package com.s8.core.web.helium.http2.std.in.hpack;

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
	public static class Entry {

		
		public final Http2RequestHeader header;

		public final int size;
		
		public boolean hasBeenDropped = false;
		
		
		public Entry(Http2RequestHeader header, int size) {
			super();
			this.header = header;
			this.size = size;
		}
	}
	
	
	
	/*
	public int getIndex(Entry entry) {
		int index = insert - entry.position;
		if(index<0) {
			// take in account the circular buffer effect
			index+=capacity;
		}
		return index+HPACK_StaticTable.OFFSET;
	}
	*/
	


	/**
	 * Typical min size for an header, calculated so that there is no collisions.
	 */
	public final static int BASE_HEADER_SIZE = 4;


	/**
	 * circular buffer
	 */
	private Entry[] entries;



	/**
	 * maximum size for the dynamicTable
	 */
	private int maximumSize;


	/**
	 * length of the underlying table
	 */
	private int capacity;

	/**
	 * number of headers within the underlying array
	 */
	private int length;


	/**
	 * Size of the table, according to RFC 7541 (HPACK)/4.1
	 */
	private int size;

	/**
	 * Tells us whetether the table is empty or not
	 */
	private boolean isEmpty;

	/**
	 * index at which occurred last insertion
	 */
	private int insert;


	/**
	 * index at which will occur next deletion
	 */
	private int drop;


	/**
	 * 
	 * @param mapping
	 */
	public HPACK_DynamicTable(int maximumSize) {
		super();
		
		this.maximumSize = maximumSize;

		capacity = maximumSize/BASE_HEADER_SIZE;
		entries = new Entry[capacity];

		size = 0;
		length = 0;
		isEmpty = true;

	}
	


	public Http2RequestHeader get(int index) {
		if(!isEmpty) {
			int i = (insert-index)%capacity;
			return entries[i].header;
		}
		else {
			return null;
		}
	}
	
	
	
	public int getIndexForPosition(int position) {
		return (insert - position) % capacity;
	}


	public Http2RequestHeader getByIndex(int index) {
		if(!isEmpty) {
			int i = (insert - index) % capacity;
			return entries[i].header;
		}
		else {
			return null;
		}
	}

	
	public Http2RequestHeader getByPosition(int position) {
		if(!isEmpty) {
			Entry entry = entries[position];
			return entry != null ? entry.header : null;
		}
		else {
			return null;
		}
	}

	/**
	 * Structure is the following:
	 *
	 * entries[0] = null;
	 * ...
	 * entries[drop] = oldest element;
	 * entries[drop+1] = second oldest element;
	 * ...
	 * entries[insert-1] = second newest element;
	 * entries[insert] = newest element;
	 * entries[insert+1] = null;
	 * ...
	 * entries[capacity-1] = null;
	 *
	 * 
	 * 
	 * 
	 * 
	 * @param header
	 * @param objectSize
	 */
	public void addHeader(Http2RequestHeader header) {

		int headerSize = header.getSize();
		
		size += headerSize;
		length += 1;
		
		
		if(!isEmpty) {
			// entry eviction until table size becomes valid
			Entry droppedEntry;
			while(size>maximumSize) {
				droppedEntry = entries[drop];
				size -= droppedEntry.size;
				droppedEntry.hasBeenDropped = true;
				length -= 1;
				drop = (drop + 1) % capacity;
			}
			
			// eventually add new header
			insert = (insert + 1) % capacity;
			Entry entry = new Entry(header, headerSize);
			entries[insert] = entry;
			//entry.position = insert;
			
		}
		else { // isEmpty
			insert = 0;
			drop = 0;
			Entry entry = new Entry(header, headerSize);
			entries[insert] = entry;
			isEmpty = false;
		}
	}


	public void resize(int newMaximumSize) {
		int resizedCapacity = newMaximumSize/BASE_HEADER_SIZE;
		Entry[] resizedEntries = new Entry[resizedCapacity];
		if(!isEmpty) {
			
			int resizedLength = length<resizedCapacity?length:resizedCapacity;
			
			int resizedInsert = resizedLength-1;
			int resizedDrop = (resizedInsert-resizedLength-1)%resizedCapacity;
			
			int i, ri;
			Entry entry;
			for(int k=0; k<resizedLength; k++) {
				i = (insert-k)%capacity;
				ri = (resizedInsert-k)%resizedCapacity;
				entry = entries[i];
				
				Entry rEntry = new Entry(entry.header, entry.size);
				resizedEntries[ri] = rEntry;
			}
			
			// swap
			
			length = resizedLength;
			insert = resizedInsert;
			drop = resizedDrop;
			isEmpty = length>0;
		}
		entries = resizedEntries;
		capacity = resizedCapacity;
	}
	

}
