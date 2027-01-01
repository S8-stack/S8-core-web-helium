package com.s8.core.web.helium.http2.std.out.hpack;

import com.s8.core.web.helium.http2.std.out.response.Http2ResponseHeader;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;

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



	private final HPACK_Table table;
	
	
	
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
	public HPACK_DynamicTable(HPACK_Table table, int maximumSize) {
		super();
		
		this.table = table;
		this.maximumSize = maximumSize;

		capacity = maximumSize/BASE_HEADER_SIZE;
		entries = new Entry[capacity];

		size = 0;
		length = 0;
		isEmpty = true;

	}
	
	
	
	int getIndexForPosition(int position) {
		/* floorMod: insert < position once the circular buffer has wrapped */
		return Math.floorMod(insert - position, capacity);
	}


	public Object getByIndex(int index) {
		if(!isEmpty) {
			int i = Math.floorMod(insert - index, capacity);
			return entries[i].header;
		}
		else {
			return null;
		}
	}

	
	public Object getByPosition(int position) {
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
	public void addHeader(Http2ResponseHeader header) {

		
		int entrySize = header.getSize();
		
		if(entrySize > maximumSize) {
			/* RFC 7541/4.4: an entry larger than the table empties it, and is not stored */
			while(length > 0) {
				Entry droppedEntry = entries[drop];
				droppedEntry.hasBeenDropped = true;
				table.onEntryDropped(droppedEntry);
				length -= 1;
				drop = (drop + 1) % capacity;
			}
			size = 0;
			isEmpty = true;
			return;
		}
		
		size += entrySize;
		length += 1;
		
		
		if(!isEmpty) {
			// entry eviction until table size becomes valid
			Entry droppedEntry;
			while(size>maximumSize) {
				droppedEntry = entries[drop];
				size -= droppedEntry.size;
				droppedEntry.hasBeenDropped = true;
				table.onEntryDropped(droppedEntry);
				length -= 1;
				drop = (drop + 1) % capacity;
			}
			
			// eventually add new header
			insert = (insert + 1) % capacity;
			
			Entry entry = new Entry(insert, false, header, entrySize);
			entries[insert] = entry;
			//entry.position = insert;
			table.onEntryInserted(entry);
			
		}
		else { // isEmpty
			insert = 0;
			drop = 0;
			
			Entry entry = new Entry(insert, false, header, entrySize);
			entries[insert] = entry;
			table.onEntryInserted(entry);
			isEmpty = false;
		}
	}


	public void resize(int newMaximumSize) {
		int resizedCapacity = newMaximumSize/BASE_HEADER_SIZE;
		Entry[] resizedEntries = new Entry[resizedCapacity];
		if(!isEmpty) {
			table.onClearEntries();
			
			int resizedLength = length<resizedCapacity?length:resizedCapacity;
			
			int resizedInsert = resizedLength-1;
			int resizedDrop = (resizedInsert-resizedLength-1)%resizedCapacity;
			
			int i, ri;
			Entry entry;
			for(int k=0; k<resizedLength; k++) {
				i = (insert-k)%capacity;
				ri = (resizedInsert-k)%resizedCapacity;
				entry = entries[i];
				
				Entry rEntry = new Entry(ri, false, entry.header, entry.size);
				resizedEntries[ri] = rEntry;
				table.onEntryInserted(rEntry);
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
	
	
	public void DEBUG_print() {
		System.out.println("<dynamic-table>");
		LOG.record(DEBUG, HPACK_DynamicTable.class, null, "HPACK_DynamicTable", "<dynamic-table>");
		int i = drop;
		while(i <= insert) {
			System.out.println("\t["+i+"] entry = "+entries[i].header);
			LOG.record(DEBUG, HPACK_DynamicTable.class, null, "HPACK_DynamicTable", "["+i+"] entry = "+entries[i].header);
			i = i+1;
		}
		System.out.println("</dynamic-table>");
		LOG.record(DEBUG, HPACK_DynamicTable.class, null, "HPACK_DynamicTable", "</dynamic-table>");
	}
	

}
