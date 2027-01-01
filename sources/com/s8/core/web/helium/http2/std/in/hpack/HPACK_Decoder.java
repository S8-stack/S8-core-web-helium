package com.s8.core.web.helium.http2.std.in.hpack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;

/**
 * 
 * 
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
public class HPACK_Decoder {
	
	
	private final HPACK_Table table;
	
	protected boolean isVerbose;
	
	
	/**
	 * 
	 * @param request: The process currently built and on which decoded header fields are appended
	 */
	public HPACK_Decoder(int dynamicTableMaxSize, boolean isVerbose) {
		super();
		
		table = new HPACK_Table(dynamicTableMaxSize);
		this.isVerbose = isVerbose;
	}

	
	

	
	@FunctionalInterface
	public interface Callback {
		
		public void onDecoded(Http2RequestHeader header);
	}

	
	public void decode(HPACK_Data data, Callback callback) throws IOException {
		while(data.isLimitNotReached()) {
			decodeHeader(data, callback);
		}
	}

	/**
	 * Decode a complete header block.
	 * 
	 * @param data        the block
	 * @param maxListSize maximum for the sum of the sizes of the headers. A few
	 *                    bytes of HPACK can refer to a large entry of the table, so
	 *                    limiting the size of the block is not enough.
	 * @throws IOException if the block is invalid or too large
	 */
	public List<Http2RequestHeader> decode(HPACK_Data data, int maxListSize) throws IOException {
		List<Http2RequestHeader> headers = new ArrayList<>();
		long size = 0;
		while(data.isLimitNotReached()) {
			int n = headers.size();
			decodeHeader(data, header -> headers.add(header));
			if(headers.size() > n) {
				size += headers.get(n).getSize();
				if(size > maxListSize) { throw new IOException("[HPACK_Decoder] header list too large"); }
			}
		}
		return headers;
	}


	private void decodeHeader(HPACK_Data data, Callback callback) throws IOException {

		byte b = data.getByte();

		if((b & 0x80)==0x80) { // bits-pattern: 1*******
			callback.onDecoded(decodeIndexedHeader(b, data));
		}
		/**
		 * decode with incremental indexing
		 */
		else if((b & 0b11000000) == 0b01000000) { // bits-pattern: 01******
			callback.onDecoded(decodeLiteralHeaderWithIncrementalIndexing(b, data));
			
		}
		else if((b & 0b11110000) == 0b00000000) { // bits-pattern: 0000****
			callback.onDecoded(decodeLiteralHeaderWithoutIndexing(b, data));
		}
		else if((b & 0b11110000) == 0b00010000) { // bits-pattern: 0001****
			callback.onDecoded(decodeNeverIndexedLiteralHeader(b, data));
		}
		else if((b & 0b11100000) == 0b00100000) { // bits-pattern: 001*****
			onTableSizeUpdate(b, data);
		}
		else {
			throw new IOException("[HPACK_Decoder] Unsupported bit-pattern at forking");
		}
	}	




	/**
	 * 
	 * <p>
	 * An indexed header field representation identifies an entry in either the static 
	 * table or the dynamic table (see Section 2.3). An indexed header field 
	 * representation causes a header field to be added to the decoded header 
	 * list, as described in Section 3.2.
	 * </p>
	 * <pre>
	 *   0   1   2   3   4   5   6   7
	 * +---+---+---+---+---+---+---+---+
	 * | 1 | Index (7+)                |
	 * +---+---------------------------+
	 *  Figure 5: Indexed Header Field
	 * </pre>
	 * <p>
	 * An indexed header field starts with the ’1’ 1-bit pattern, followed
	 * by the index of the matching header field, represented as an integer 
	 * with a 7-bit prefix (see Section 5.1). 
	 * The index value of 0 is not used. It MUST be treated as a decoding
	 * error if found in an indexed header field representation.
	 * </p>
	 * @author pc
	 *
	 */
	private Http2RequestHeader decodeIndexedHeader(byte b, HPACK_Data data) throws IOException {
		int index = data.getInteger(b, 7, 28);
		Http2RequestHeader header = table.getHeader(index);
		/* some entries of the static table only have a name */
		return header.value != null ? header : header.createFromTemplate("");
	}

	

	/** 
	 * <h1>  Literal Header Field with Incremental Indexing </h1>
	 * <pre>
	 *   0   1   2   3   4   5   6   7
	 * +---+---+---+---+---+---+---+---+
	 * | 0 | 1 | Index (6+)            |
	 * +---+---+-----------------------+
	 * | H | Value Length (7+)         |
	 * +---+---------------------------+
	 * | Value String (Length octets)  |
	 * +-------------------------------+
	 * Figure 6: Literal Header Field with Incremental Indexing -- Indexed Name
	 * </pre> 
	 * <pre>
	 *   0   1   2   3   4   5   6   7
	 * +---+---+---+---+---+---+---+---+
	 * | 0 | 1 | 0                     |
	 * +---+---+-----------------------+
	 * | H | Name Length (7+)          |
	 * +---+---------------------------+
	 * | Name String (Length octets)   |
	 * +---+---------------------------+
	 * | H | Value Length (7+)         |
	 * +---+---------------------------+
	 * | Value String (Length octets)  |
	 * +-------------------------------+
	 * Figure 7: Literal Header Field with Incremental Indexing -- New Name
	 * </pre>
	 * <p>
	 * If the header field name matches the header field name of an entry 
	 * stored in the static table or the dynamic table, the header field 
	 * name can be represented using the index of that entry. In this case, 
	 * the index of the entry is represented as an integer with a 6-bit 
	 * prefix (see Section 5.1). This value is always non-zero.
	 * </p>
	 * <p>
	 * Otherwise, the header field name is represented as a string literal 
	 * (see Section 5.2). A value 0 is used in place of the 6-bit index, 
	 * followed by the header field name.
	 * </p>
	 * <p>
	 * Either form of header field name representation is followed by the 
	 * header field value represented as a string literal (see Section 5.2).
	 * </p>
	 * @author pc
	 *
	 * @param b : forking byte
	 * @param data : headers data
	 */
	private Http2RequestHeader decodeLiteralHeaderWithIncrementalIndexing(byte b, HPACK_Data data) throws IOException {

		int nameIndex = data.getInteger(b, 6, 28);

		/* Figure 7: Literal Header Field with Incremental Indexing -- New Name */
		if(nameIndex==0) {

			// reading name literal
			byte[] nameBytes = data.getStringBytes();
				
			// get header value
			String value =  new String(data.getStringBytes(), StandardCharsets.ISO_8859_1);
				
			Http2RequestHeader header = new Http2RequestHeader(nameBytes, value);
			
			table.add(header);
			
			return header;
				
		}
		/* Figure 6: Literal Header Field with Incremental Indexing -- Indexed Name */
		else {
			Http2RequestHeader referencedHeader = table.getHeader(nameIndex);
				
			// get header value
			String value = new String(data.getStringBytes(), StandardCharsets.ISO_8859_1);
						
			Http2RequestHeader header = referencedHeader.createFromTemplate(value);
			
			table.add(header);
			
			return header;
		}
	}
	
	
	

	/**
	 * <h1>[RFC-7541/6.2.2.] Literal Header Field without Indexing</h1>
	 * <pre>
	 *   0   1   2   3   4   5   6   7
	 * +---+---+---+---+---+---+---+---+
	 * | 0 | 0 | 0 | 0 |  Index (4+)   |
	 * +---+---+-----------------------+
	 * | H |     Value Length (7+)     |
	 * +---+---------------------------+
	 * | Value String (Length octets)  |
	 * +-------------------------------+
	 * Figure 8: Literal Header Field without Indexing -- Indexed Name
	 * </pre>
	 * 
	 * <pre>
	 *   0   1   2   3   4   5   6   7
	 * +---+---+---+---+---+---+---+---+
	 * | 0 | 0 | 0 | 0 |       0       |
	 * +---+---+-----------------------+
	 * | H |     Name Length (7+)      |
	 * +---+---------------------------+
	 * |  Name String (Length octets)  |
	 * +---+---------------------------+
	 * | H |     Value Length (7+)     |
	 * +---+---------------------------+
	 * | Value String (Length octets)  |
	 * +-------------------------------+
	 * Figure 9: Literal Header Field without Indexing -- New Name
	 * </pre>
	 * <p>
	 * A literal header field without indexing representation starts with the '0000'
	 * 4-bit pattern.
	 * </p>
	 * <p>
	 * If the header field name matches the header field name of an entry stored in
	 * the static table or the dynamic table, the header field name can be
	 * represented using the index of that entry. In this case, the index of the
	 * entry is represented as an integer with a 4-bit prefix (see Section 5.1).
	 * This value is always non-zero.
	 * </p>
	 * <p>
	 * Otherwise, the header field name is represented as a string literal (see
	 * Section 5.2). A value 0 is used in place of the 4-bit index, followed by the
	 * header field name. Either form of header field name representation is followed 
	 * by the header field value represented as a string literal (see Section 5.2).
	 * </p>
	 *
	 * @param b : forking byte
	 * @param data : headers data
	 */
	private Http2RequestHeader decodeLiteralHeaderWithoutIndexing(byte b, HPACK_Data data) throws IOException {

		int nameIndex = data.getInteger(b, 4, 28);

		/* Figure 7: Literal Header Field with Incremental Indexing -- New Name */
		if(nameIndex==0) {

			// reading name literal
			byte[] nameBytes = data.getStringBytes();
				
			// get header value
			String value =  new String(data.getStringBytes(), StandardCharsets.ISO_8859_1);
				
			return new Http2RequestHeader(nameBytes, value);
				
		}
		/* Figure 6: Literal Header Field with Incremental Indexing -- Indexed Name */
		else {
			Http2RequestHeader referencedHeader = table.getHeader(nameIndex);
				
			// get header value
			String value = new String(data.getStringBytes(), StandardCharsets.ISO_8859_1);
						
			return referencedHeader.createFromTemplate(value);
		}
	}

	/**
	 * <h1>[RFC-7541/6.2.3.]  Literal Header Field Never Indexed</h1>
	 * <p>
	 * A literal header field never-indexed representation starts with the
	 * '0001' 4-bit pattern. .
	 * </p>
	 * @see WithoutIndexing
	 * @author pc
	 *
	 *
	 * @param b : forking byte
	 * @param data : headers data
	 */
	private Http2RequestHeader decodeNeverIndexedLiteralHeader(byte b, HPACK_Data data) throws IOException {

		int nameIndex = data.getInteger(b, 4, 28);

		/* Figure 7: Literal Header Field with Incremental Indexing -- New Name */
		if(nameIndex==0) {

			// reading name literal
			byte[] nameBytes = data.getStringBytes();
				
			// get header value
			String value =  new String(data.getStringBytes(), StandardCharsets.ISO_8859_1);
				
			return new Http2RequestHeader(nameBytes, value);
				
		}
		/* Figure 6: Literal Header Field with Incremental Indexing -- Indexed Name */
		else {
			Http2RequestHeader referencedHeader = table.getHeader(nameIndex);
				
			// get header value
			String value = new String(data.getStringBytes(), StandardCharsets.ISO_8859_1);
						
			return referencedHeader.createFromTemplate(value);
		}
	}


	/**
	 * 
	 * @param b
	 * @param data
	 */
	private void onTableSizeUpdate(byte b, HPACK_Data data) throws IOException {
		int newSize = data.getInteger(b, 5, 28);
		if(isVerbose) {
			System.out.println("[HPACK_Decoder]: table size update request to "+newSize+", performed");	
			LOG.record(DEBUG, HPACK_Decoder.class, null, "HPACK_Decoder", "table size update request to "+newSize+", performed");
		}
		table.resize(newSize);
	}
	
}
