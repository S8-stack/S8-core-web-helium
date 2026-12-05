package com.s8.core.web.helium.http2.std.out.hpack;

import java.io.IOException;

import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


/**
 * 
 */
public class Encodings {

	/**
	 * 
	 * 1. Indexed Header Field (Full Header Indexed) This represents a complete
	 * header (name + value) via its table index. No changes to the dynamic table.
	 * 
	 * Prefix: 1 (1-bit pattern) Index: Integer encoded with 7-bit prefix.
	 * 
	 * <pre>
	 * 0   1   2   3   4   5   6   7
	 * +---+---+---+---+---+---+---+---+
	 * | 1 |        Index (7+)         |
	 * +---+---------------------------+
	 * </pre>
	 * 
	 * @param data
	 * @param index
	 */
	public static void encodeIndexedHeader(HPACK_Data data, int index, boolean isVerbose) {
		if(isVerbose) {
			System.out.print("[HPACK_Encoding] ecode fully indexed header with index=" + index + "\n");
			LOG.record(DEBUG, Encodings.class, null, "HPACK_Encoding", "ecode fully indexed header with index=" + index);
		}
		data.putInteger((byte) 0x80, 7, index);
	}
	
	
	
	/**
	 * 
	 * 6.2.1. Literal Header Field with Incremental Indexing
	 * 
	 * A literal header field with incremental indexing representation results in
	 * appending a header field to the decoded header list and inserting it as a new
	 * entry into the dynamic table.
	 * 
	 * <pre>
	     0   1   2   3   4   5   6   7
	   +---+---+---+---+---+---+---+---+
	   | 0 | 1 |      Index (6+)       |
	   +---+---+-----------------------+
	   | H |     Value Length (7+)     |
	   +---+---------------------------+
	   | Value String (Length octets)  |
	   +-------------------------------+
	 * </pre>
	 * 
	 * Figure 6: Literal Header Field with Incremental Indexing -- Indexed Name
	 * @throws IOException 
	 */
	public static void encodeWithIncrementalIndexing(HPACK_Data data, int nameIndex, String value, boolean isHuffmanEncoding, boolean isVerbose) throws IOException {
		
		if(isVerbose) {
			System.out.print("[HPACK_Encoding] Literal Header Field with Incremental Indexing (indexed name) \n");
			LOG.record(DEBUG, Encodings.class, null, "HPACK_Encoding", "Literal Header Field with Incremental Indexing (indexed name)");
		}
		
		data.putInteger((byte) 0x40, 6, nameIndex);
		
		data.putString(value, isHuffmanEncoding);
		
	}

	/**
	 * 6.2.1. Literal Header Field with Incremental Indexing
	 * 
	 * A literal header field with incremental indexing representation results in
	 * appending a header field to the decoded header list and inserting it as a new
	 * entry into the dynamic table.
	 * 
	 * <pre>
	 *   0   1   2   3   4   5   6   7
		+---+---+---+---+---+---+---+---+
		| 0 | 1 |           0           |
		+---+---+-----------------------+
		| H |     Name Length (7+)      |
		+---+---------------------------+
		|  Name String (Length octets)  |
		+---+---------------------------+
		| H |     Value Length (7+)     |
		+---+---------------------------+
		| Value String (Length octets)  |
		+-------------------------------+
	 * 
	 * </pre>
	 * 
	 * Figure 7: Literal Header Field with Incremental Indexing -- New Name
	 * 
	 * A literal header field with incremental indexing representation starts with
	 * the '01' 2-bit pattern.
	 * 
	 * @param data
	 * @param name
	 * @param value
	 * @param isHuffmanEncoding
	 * @throws IOException 
	 */
	public static void encodeWithIncrementalIndexing(HPACK_Data data, byte[] nameBytes, String value, boolean isHuffmanEncoding, boolean isVerbose) throws IOException {
		
		if(isVerbose) {
			System.out.print("[HPACK_Encoding] Literal Header Field with Incremental Indexing (literal name) \n");
			LOG.record(DEBUG, Encodings.class, null, "HPACK_Encoding", "Literal Header Field with Incremental Indexing (literal name)");
		}
		
		data.putByte((byte) 0x40);
		
		data.putString(nameBytes, isHuffmanEncoding);
		
		data.putString(value, isHuffmanEncoding);
		
	}
	
	
	/**
	 * Literal Header Field without Indexing This adds the header to the decoded
	 * list but does not add it to the dynamic table.
	 * 
	 * Prefix: 0000 (4-bit pattern)
	 * 
	 * <pre>
	0   1   2   3   4   5   6   7
	+---+---+---+---+---+---+---+---+
	| 0 | 0 | 0 | 0 |  Index (4+)   |
	+---+---+-----------------------+
	| H |     Value Length (7+)     |
	+---+---------------------------+
	| Value String (Length octets)  |
	+-------------------------------+
	 * </pre>
	 * 
	 * @param data
	 * @param nameIndex
	 * @param value
	 * @param isHuffmanEncoding
	 * @throws IOException 
	 */
	public static void encodeWithoutIndexing(HPACK_Data data, int nameIndex, String value, boolean isHuffmanEncoding) throws IOException {
		
		//data.putInteger((byte) 0x10, 4, nameIndex);
		data.putInteger((byte) 0x00, 4, nameIndex);
		
		data.putString(value, isHuffmanEncoding);
		
	}
	
	
	
	
	
	
	/**
	 * Literal Header Field without Indexing This adds the header to the decoded
	 * list but does not add it to the dynamic table.
	 * 
	 * Prefix: 0000 (4-bit pattern)
	 * 
	 * <pre>
	0   1   2   3   4   5   6   7
	+---+---+---+---+---+---+---+---+
	| 0 | 0 | 0 | 0 |       0       |
	+---+---+-----------------------+
	| H |     Name Length (7+)      |
	+---+---------------------------+
	|  Name String (Length octets)  |
	+---+---------------------------+
	| H |     Value Length (7+)     |
	+---+---------------------------+
	| Value String (Length octets)  |
	+-------------------------------+
	 * </pre>
	 * 
	 * @param data
	 * @param name
	 * @param value
	 * @param isHuffmanEncoding
	 * @throws IOException 
	 */
	public static void encodeWithoutIndexing(HPACK_Data data, byte[] nameBytes, String value, boolean isHuffmanEncoding) throws IOException {
		
		data.putByte((byte) 0x00);
		
		data.putString(nameBytes, isHuffmanEncoding);
		
		data.putString(value, isHuffmanEncoding);
	}
	
	
	
	/**
	 * 
	 * This adds the header to the decoded list but never adds it to the dynamic
	 * table. It signals sensitive data (e.g., to mitigate attacks like CRIME);
	 * intermediaries must preserve this representation.
	 * 
	 * Prefix: 0001 (4-bit pattern)
	 * 
	 * <pre>
	0   1   2   3   4   5   6   7
	+---+---+---+---+---+---+---+---+
	| 0 | 0 | 0 | 1 |  Index (4+)   |
	+---+---+-----------------------+
	| H |     Value Length (7+)     |
	+---+---------------------------+
	| Value String (Length octets)  |
	+-------------------------------+
	 * </pre>
	 * 
	 * @param data
	 * @param nameIndex
	 * @param value
	 * @param isHuffmanEncoding
	 * @throws IOException 
	 */
	public static void encodeAsNeverIndexed(HPACK_Data data, int nameIndex, String value, boolean isHuffmanEncoding) throws IOException {
		
		//data.putInteger((byte) 0x10, 4, nameIndex);
		data.putInteger((byte) 0x00, 4, nameIndex);
		
		data.putString(value, isHuffmanEncoding);
	}
	
	
	
	/**
	 * 
	 * This adds the header to the decoded list but never adds it to the dynamic
	 * table. It signals sensitive data (e.g., to mitigate attacks like CRIME);
	 * intermediaries must preserve this representation.
	 * 
	 * Prefix: 0001 (4-bit pattern)
	 * 
	 * <pre>
	 0   1   2   3   4   5   6   7
+---+---+---+---+---+---+---+---+
| 0 | 0 | 0 | 1 |       0       |
+---+---+-----------------------+
| H |     Name Length (7+)      |
+---+---------------------------+
|  Name String (Length octets)  |
+---+---------------------------+
| H |     Value Length (7+)     |
+---+---------------------------+
| Value String (Length octets)  |
+-------------------------------+
	 * </pre>
	 * 
	 * @param data
	 * @param nameIndex
	 * @param value
	 * @param isHuffmanEncoding
	 * @throws IOException 
	 */
	public static void encodeAsNeverIndexed(HPACK_Data data, byte[] nameBytes, String value, boolean isHuffmanEncoding) throws IOException {
		
		data.putByte((byte) 0x10);
		
		data.putString(nameBytes, isHuffmanEncoding);
		
		data.putString(value, isHuffmanEncoding);
	}
	
	

}
