package com.s8.core.web.helium.http2.v2.out.hpack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.out.response.Http2ResponseHeader;

public class HPACK_Table {
	
	private final HPACK_DynamicTable dynamicTable;
	
	private final Map<String, Entry> byNameMap = new HashMap<>();

	private final Map<String, Entry> byReadingMap = new HashMap<>();

	private final boolean isVerbose;

	public HPACK_Table(int dynamicTableMaxSize, boolean isVerbose) {
		super();

		dynamicTable = new HPACK_DynamicTable(this, dynamicTableMaxSize);
		
		onClearEntries();
		
		this.isVerbose = isVerbose;
			
	}
	
	

	void onClearEntries() {
		byNameMap.clear();
		byReadingMap.clear();
		
		List<Http2ResponseHeader> staticHeaders = HPACK_StaticTable.TABLE.entries;
		int n = staticHeaders.size();
		for(int i = 0; i<n; i++) {
			Http2ResponseHeader header = staticHeaders.get(i);
			int entrySize = header.getSize();
			byNameMap.put(header.getNormalizedName(), new Entry(i, true, header, entrySize));
			
			if(header.value != null) {
				byReadingMap.put(header.getReading(), new Entry(i, true, header, entrySize));	
			}
		}
	}

	void onEntryInserted(Entry entry) {
		Http2ResponseHeader header = entry.header;
		byNameMap.put(header.getNormalizedName(), entry);
		byReadingMap.put(header.getReading(), entry);
		
		if(isVerbose) {
			dynamicTable.DEBUG_print();	
		}
	}

	
	/**
	 * 
	 * @param entry
	 */
	void onEntryDropped(Entry entry) {
		Http2ResponseHeader header = entry.header;

		String name = header.getNormalizedName();
		Entry storedEntry = byNameMap.get(name);
		if(storedEntry!= null && storedEntry.hasBeenDropped && !storedEntry.isStatic) { 
			byNameMap.remove(name); 
		}

		String reading = header.getReading();
		storedEntry = byReadingMap.get(reading);
		if(storedEntry!= null && storedEntry.hasBeenDropped && !storedEntry.isStatic) { 
			byReadingMap.remove(reading);
		}
	}
	
	

	public int findMatchingName(Http2HeaderField field) {
		if(field.nameStaticIndex >=0) {
			return field.nameStaticIndex;
		}
		else {
			Entry entry = byNameMap.get(field.normalizedName);
			if(entry == null) {
				return -1;
			}
			else if(entry.isStatic) {
				return entry.position + 1;
			}
			else if(!entry.hasBeenDropped) {
				return dynamicTable.getIndexForPosition(entry.position) + HPACK_StaticTable.OFFSET;
			}
			else {
				return -1;
			}	
		}
		
	}

	public int findMatchingReading(Http2ResponseHeader header) {
		Entry entry = byReadingMap.get(header.getReading());
		if(entry == null) {
			return -1;
		}
		else if(entry.isStatic) {
			return entry.position + 1;
		}
		else if(!entry.hasBeenDropped) {
			return dynamicTable.getIndexForPosition(entry.position) + HPACK_StaticTable.OFFSET;
		}
		else {
			return -1;
		}
	}



	public void addHeader(Http2ResponseHeader header) {
		dynamicTable.addHeader(header);
	}
}
