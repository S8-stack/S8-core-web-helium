package com.s8.core.web.helium.http2.std.in.hpack;

import java.io.IOException;

import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;

/**
 * <p>
 * HPACK uses two tables for associating header fields to indexes. The static
 * table (see Section 2.3.1) is predefined and contains common header fields
 * (most of them with an empty value). The dynamic table (see Section 2.3.2) is
 * dynamic and can be used by the encoder to index header fields repeated in the
 * encoded header lists.
 * </p>
 * <p>
 * These two tables are combined into a single address space for defining index
 * values (see Section 2.3.3).
 * </p>
 * 
 * @author pc
 *
 */
public class HPACK_Table {

	private final HPACK_DynamicTable dynamicTable;


	public HPACK_Table(int dynamicTableMaxSize) {
		super();

		dynamicTable = new HPACK_DynamicTable(dynamicTableMaxSize);
		
			
	}
	
	public Http2RequestHeader getHeader(int index) throws IOException {
		if(index < 1) { throw new IOException("[HPACK_Table] invalid index: "+index); }
		if(index<HPACK_StaticTable.OFFSET) {
			return HPACK_StaticTable.TABLE.getByIndex(index);
		}
		else {
			return dynamicTable.get(index - HPACK_StaticTable.OFFSET);
		}
	}

	
	

	public void add(Http2RequestHeader header) {
		dynamicTable.addHeader(header);
	}
	


	public void resize(int dynamicTableMaxSize) throws IOException {
		dynamicTable.resize(dynamicTableMaxSize);
	}
	

}
