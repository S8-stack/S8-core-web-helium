package com.s8.core.web.helium.http2.v2.out.headers;

import java.util.HashMap;
import java.util.Map;

import com.s8.core.web.helium.http2.v2.hpack.HPACK_Context;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_DynamicTable;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_HeaderEntry;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_StaticTable;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_DynamicTable.Entry;
import com.s8.core.web.helium.http2.v2.messages.Http2HeaderIndexing;
import com.s8.core.web.helium.http2.v2.messages.Http2HeaderRefresh;
import com.s8.core.web.helium.http2.v2.messages.Http2RequestHeader;

public class HPACK_Encoder {
	

	private boolean isVerbose;

	private boolean isHuffmanEncoding = true;


	public final static int NB_MAP_BUCKETS = 256;
	
	private final HPACK_DynamicTable dynamicTable;
	
	private final Map<String, HPACK_DynamicTable.Entry> byNameMap = new HashMap<>();
	
	private final Map<String, HPACK_DynamicTable.Entry> byReadingMap = new HashMap<>();

	public HPACK_Encoder(HPACK_Context context, int dynamicTableMaxSize, boolean isHuffmanEncoding, boolean isVerbose) {
		super();
		
		clear();
		
		
		dynamicTable = new HPACK_DynamicTable(dynamicTableMaxSize) {
			public @Override void onClearEntries() {
				clear();
			}

			public @Override void onEntryInserted(Entry entry) {
				Http2ResponseHeader header = (Http2ResponseHeader) entry.object;
				byNameMap.put(header.getName(), entry);
				byReadingMap.put(header.getReading(), entry);
			}

			public @Override void onEntryDropped(Entry entry) {
				Http2ResponseHeader header = (Http2ResponseHeader) entry.object;
				
				String name = header.getName();
				Entry storedEntry = byNameMap.get(name);
				if(storedEntry!= null && storedEntry.hasBeenDropped) { byNameMap.remove(name); }
				
				String reading = header.getName();
				storedEntry = byReadingMap.get(name);
				if(storedEntry!= null && storedEntry.hasBeenDropped) { byReadingMap.remove(reading); }
			}
			
		};		
		
		this.isVerbose = isVerbose;
		this.isHuffmanEncoding = isHuffmanEncoding;
	}

	public void encode(HPACK_Data data, Http2RequestHeader... headers) {
		for(Http2RequestHeader header : headers) {
			encode(data, header);
		}
	}

	/**
	 * Find best possible encoding
	 * @param header
	 * @return is writing successful
	 */
	public void encode(HPACK_Data data, Http2ResponseHeader header) {

		if(isVerbose) {
			System.out.println("[HPACK] EncodingTable: start to encode "+header+" ...");
		}
		

		Http2HeaderField type = header.field;
		int index;
		if((index = findMatchingReading(header)) >= 0) {
			if(isVerbose) {
				System.out.println("\tchoose IndexedHeader with index = "+index);
			}
			Encodings.encodeIndexedHeader(data, index);
		}
		else if(type.behavior == Http2HeaderIndexing.FULL) {
			index = findMatchingName(header);
			
						/* <name> */
						if(index >= 0) {
							if(isVerbose) {
								System.out.print("[HPACK_Encoding] indexed name with index=" + index + "\n");
							}
							
							/*
							 * Literal Header Field with Indexing (Incremental Indexing).
							 * This adds the header to the decoded list and inserts it into the dynamic table (for future indexing).
							 * 
							 * Indexed Name (name from table):
							 * 
							 * 0   1   2   3   4   5   6   7
							 * +---+---+---+---+---+---+---+---+
							 * | 0 | 1 |      Index (6+)       |
							 * +---+---+-----------------------+
							 * | H |     Value Length (7+)     |
							 * +---+---------------------------+
							 * | Value String (Length octets)  |
							 * +-------------------------------+
							 */
							
							/* intermediate : only sharing header's name index */
							data.putInteger((byte) 0x40, 6, index);
							
							data.putString(header.getValue(), isHuffmanEncoding);
						}
						else {
							if(isVerbose) {
								System.out.print("[HPACK_Encoding] new name \n");
							}
							
							/**
							 * Literal Name (new name):
							 * 
							 * 0   1   2   3   4   5   6   7
							 * +---+---+---+---+---+---+---+---+
							 * | 0 | 1 |           0           |
							 * +---+---+-----------------------+
							 * | H |     Name Length (7+)      |
							 * +---+---------------------------+
							 * |  Name String (Length octets)  |
							 * +---+---------------------------+
							 * | H |     Value Length (7+)     |
							 * +---+---------------------------+
							 * | Value String (Length octets)  |
							 * +-------------------------------+
							 */
							/* least favourable: complete encoding */
							data.putByte((byte) 0x40);
							
							data.putString(header.getName(), isHuffmanEncoding);
							
							data.putString(header.getValue(), isHuffmanEncoding);
						}
		}
		else if(type.behavior == Http2HeaderIndexing.NAME) {
			index = findMatchingName(header);
			
			/* <name> */
			if(index >= 0) {
				/*
				 * Literal Header Field without Indexing
				 * 
				 * 0   1   2   3   4   5   6   7
				 * +---+---+---+---+---+---+---+---+
				 * | 0 | 0 | 0 | 0 |  Index (4+)   |
				 * +---+---+-----------------------+
				 * | H |     Value Length (7+)     |
				 * +---+---------------------------+
				 * | Value String (Length octets)  |
				 * +-------------------------------+
				 * 
				 */
				data.putInteger((byte) 0x10, 4, index);
				
				data.putString(header.getValue(), isHuffmanEncoding);
			}
			else {
				
			}
			
		}
						

						

						/* </value> */
						
						// THEN store (order is significant)
						addHeader(header);
			
		}
		else if(type.behavior == Http2HeaderIndexing.NAME) {
			
			
		}

		/* most favorable: direct index */
		switch(type.behavior) {
		case FULL:
		
			
			
		case FEW_STATES:

			
			else if((index = findMatchingName(header)) >= 0) {
				if(isVerbose) {
					System.out.println("\tchoose IndexedHeader with index = "+index);
				}
				return enco
			}

		case ALWAYS_RENEWED:
		default:

			/* At this point, we can only go for literal encoding */			
			return forkLiteralEncoding(header, data);
			
		}
	}

	


	private void encodeIndexedHeader(HPACK_Data data, int index) {
		data.putInteger((byte) 0x80, 7, index);
	}
	
	
	private void encodeLiteralHeader(HPACK_Data data, int index) {
		// encode
		encodeLiteralHeader(data, (byte) 0x40, 6, index);
	}
	
	/**
	 * 
	 * @param header
	 * @param data
	 */
	private void encodeLiteralHeader(HPACK_Data data, byte b, int prefixLength, int index) {

	
			if(isVerbose) {
				System.out.print("[HPACK_Encoding] indexed name with index=" + index + "\n");
			}
			/* intermediate : only sharing header's name index */
			data.putInteger(b, prefixLength, index);
		
	}


	private boolean forkLiteralEncoding(Http2ResponseHeader header, HPACK_Data data) {

		switch(header.field.behavior) {
		case Http2HeaderRefresh.STATIC_OVER_CONNECTION:
		case Http2HeaderRefresh.FEW_STATES:
			if(isVerbose) {
				System.out.print("\tchoose IncrementalIndexing with ");
			}
			
			
			return true;
			
		case Http2HeaderRefresh.ALWAYS_RENEWED:
			if(isVerbose) {
				System.out.print("\tchoose NeverIndexed with ");
			}
			encodeLiteralHeader((byte) 0x10, 4, header, data);
			return true;
		}
		return false;
	}




	/**
	 * 
	 * @param header
	 * @param data
	 */
	private void encodeLiteralHeader(byte b, int prefixLength, Http2ResponseHeader header, HPACK_Data data) {

	
		
	}

	

	public static class Bucket {

		public HPACK_HeaderEntry head;

		public HPACK_HeaderEntry tail;

		public void append(HPACK_HeaderEntry entry) {
			if(tail!=null) {
				tail.next = entry;
				entry.previous = tail;
				tail = entry;
			}
			else {
				head = entry;
				tail = entry;
			}
		}

		public void remove(HPACK_HeaderEntry entry) {
			entry.relink();

			if(entry.previous==null) { // entry is the current head
				head = entry.next;
			}
			if(entry.next==null) { // entry is the current tail
				tail = entry.previous;
			}
		}
		
		public int getFirstIndex() {
			if(head!=null) {
				return head.getIndex();
			}
			else {
				return -1;
			}
		}
		
		public int getMatchingIndex(String value) {
			HPACK_HeaderEntry entry = head;
			while(entry!=null) {
				if(entry.getHeader().isValueEqualTo(value)) {
					return entry.getIndex();
				}
				entry = entry.next;
			}
			return -1;
		}
	}




	private Bucket[] buckets;

	
	public void addHeader(Http2ResponseHeader header) {
		dynamicTable.add(header);
	}

	
	/**
	 * Not used (for legacy)
	 * 
	 * @param index
	 * @return
	 */
	public Http2RequestHeader getHeader(int index) {
		if(index < HPACK_StaticTable.OFFSET) {
			return HPACK_StaticTable.TABLE.get(index);
		}
		else {
			return dynamicTable.getByIndex(index - HPACK_StaticTable.OFFSET);
		}
	}


	public void resize(int dynamicTableMaxSize) {
		dynamicTable.resize(dynamicTableMaxSize);
	}

	
	private void append(HPACK_HeaderEntry entry) {
		Bucket bucket = buckets[entry.getCode()];
		bucket.append(entry);
	}

	private void remove(HPACK_HeaderEntry entry) {
		Bucket bucket = buckets[entry.getCode()];
		bucket.remove(entry);
	}
	
	
	public int findMatchingName(Http2ResponseHeader header) {
		HPACK_DynamicTable.Entry entry = byNameMap.get(header.getName());
		if(entry != null && !entry.hasBeenDropped) {
			return dynamicTable.getIndexForPosition(entry.position) + HPACK_StaticTable.OFFSET;
		}
		else {
			return -1;
		}
	}
	
	public int findMatchingReading(Http2ResponseHeader header) {
		HPACK_DynamicTable.Entry entry = byReadingMap.get(header.getReading());
		if(entry != null && !entry.hasBeenDropped) {
			return dynamicTable.getIndexForPosition(entry.position) + HPACK_StaticTable.OFFSET;
		}
		else {
			return -1;
		}
	}
	
	
	/**
	 * Clear internal map by rebuilding buckets array
	 * 
	 */
	private void clear() {
		buckets = new Bucket[NB_MAP_BUCKETS];
		for(int i=0; i<NB_MAP_BUCKETS; i++) {
			buckets[i] = new Bucket();
		}
	}
	
	
	
}
