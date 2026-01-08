package com.s8.core.web.helium.http2.v2.out.headers;

import java.util.HashMap;
import java.util.Map;

import com.s8.core.web.helium.http2.v2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.headers.Http2Header;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_Context;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_HeaderEntry;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_StaticTable;
import com.s8.core.web.helium.http2.v2.messages.Http2HeaderRefresh;

public class HPACK_Encoder {


	private boolean isVerbose;

	private boolean isHuffmanEncoding = true;


	public final static int NB_MAP_BUCKETS = 256;

	private final HPACK_Table table;


	public HPACK_Encoder(HPACK_Context context, int dynamicTableMaxSize, boolean isHuffmanEncoding, boolean isVerbose) {
		super();

		clear();

		table = new HPACK_Table(dynamicTableMaxSize);

		this.isVerbose = isVerbose;
		this.isHuffmanEncoding = isHuffmanEncoding;
	}

	public void encode(HPACK_Data data, Http2Header... headers) {
		for(Http2Header header : headers) {
			encode(data, header);
		}
	}

	/**
	 * Find best possible encoding
	 * @param header
	 * @return is writing successful
	 */
	public void encode(HPACK_Data data, Http2Header header) {

		if(isVerbose) {
			System.out.println("[HPACK] EncodingTable: start to encode "+header+" ...");
		}



		/* encode */
		int fullIndex = table.findMatchingReading(header);
		if(fullIndex >= 0) {
			Encodings.encodeIndexedHeader(data, fullIndex, isVerbose);
		}
		else if(type.behavior == Http2HeaderIndexing.FULL) {
			int nameIndex = table.findMatchingName(header);

			/* <name> */
			if(nameIndex >= 0) {
				Encodings.encodeWithIncrementalIndexing(data, nameIndex, header.getValue(), isHuffmanEncoding, isVerbose);
			}
			else {
				Encodings.encodeWithIncrementalIndexing(data, header.getName(), header.getValue(), isHuffmanEncoding, isVerbose);
			}
		}
		else if(type.behavior == Http2HeaderIndexing.NAME) {
			int nameIndex = findMatchingName(header);

			/* <name> */
			if(nameIndex >= 0) {
				/* Do not pollute table with another instance which would have the same name */
				Encodings.encodeWithoutIndexing(data, nameIndex, header.getValue(), isHuffmanEncoding);
			}
			else {
				/* add one instance of an header with this specific name */
				Encodings.encodeWithIncrementalIndexing(data, header.getName(), header.getValue(), isHuffmanEncoding, isVerbose);
			}
		}
		else if(type.behavior == Http2HeaderIndexing.NOT) {
			int nameIndex = findMatchingName(header);

			/* <name> */
			if(nameIndex >= 0) {
				/* Do not pollute table with another instance which would have the same name */
				Encodings.encodeWithoutIndexing(data, nameIndex, header.getValue(), isHuffmanEncoding);
			}
			else {
				/* add one instance of an header with this specific name */
				Encodings.encodeWithoutIndexing(data, header.getName(), header.getValue(), isHuffmanEncoding);
			}
		}
		else {
			int nameIndex = findMatchingName(header);

			/* <name> */
			if(nameIndex >= 0) {
				/* Do not pollute table with another instance which would have the same name */
				Encodings.encodeAsNeverIndexed(data, nameIndex, header.getValue(), isHuffmanEncoding);
			}
			else {
				/* add one instance of an header with this specific name */
				Encodings.encodeAsNeverIndexed(data, header.getName(), header.getValue(), isHuffmanEncoding);
			}
		}

		/* </encode> */

		// THEN store (order is significant)
		addHeader(header);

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
	public Http2Header getHeader(int index) {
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
