package com.s8.core.web.helium.http2.v2.out.hpack;

import java.io.IOException;

import com.s8.core.web.helium.http2.v2.headers.Http2Header;
import com.s8.core.web.helium.http2.v2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_Context;
import com.s8.core.web.helium.http2.v2.hpack.HPACK_Data;
import com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing;
import com.s8.core.web.helium.http2.v2.out.response.Http2ResponseHeader;

public class HPACK_Encoder {


	private boolean isVerbose;

	private boolean isHuffmanEncoding = true;


	public final static int NB_MAP_BUCKETS = 256;

	private final HPACK_Table table;


	public HPACK_Encoder(HPACK_Context context, int dynamicTableMaxSize, boolean isHuffmanEncoding, boolean isVerbose) {
		super();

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
	 * @throws IOException 
	 */
	public void encode(HPACK_Data data, Http2ResponseHeader header) throws IOException {

		if(isVerbose) {
			System.out.println("[HPACK] EncodingTable: start to encode "+header+" ...");
		}

		/* encode */
		int fullIndex = table.findMatchingReading(header);
		if(fullIndex >= 0) {
			Encodings.encodeIndexedHeader(data, fullIndex, isVerbose);
		}
		else {
			Http2HeaderField field = header.field;

			if(field.indexing == Http2HeaderIndexing.FULL) {
				int nameIndex = table.findMatchingName(field);

				/* <name> */
				if(nameIndex >= 0) {
					Encodings.encodeWithIncrementalIndexing(data, nameIndex, header.value, isHuffmanEncoding, isVerbose);
				}
				else {
					Encodings.encodeWithIncrementalIndexing(data, field.nameBytes, header.value, isHuffmanEncoding, isVerbose);
				}
			}
			else if(field.indexing == Http2HeaderIndexing.NAME) {
				int nameIndex = table.findMatchingName(field);

				/* <name> */
				if(nameIndex >= 0) {
					/* Do not pollute table with another instance which would have the same name */
					Encodings.encodeWithoutIndexing(data, nameIndex, header.value, isHuffmanEncoding);
				}
				else {
					/* add one instance of an header with this specific name */
					Encodings.encodeWithIncrementalIndexing(data, field.nameBytes, header.value, isHuffmanEncoding, isVerbose);
				}
			}
			else if(header.field.indexing == Http2HeaderIndexing.NOT) {
				int nameIndex = table.findMatchingName(field);

				/* <name> */
				if(nameIndex >= 0) {
					/* Do not pollute table with another instance which would have the same name */
					Encodings.encodeWithoutIndexing(data, nameIndex, header.value, isHuffmanEncoding);
				}
				else {
					/* add one instance of an header with this specific name */
					Encodings.encodeWithoutIndexing(data, field.nameBytes, header.value, isHuffmanEncoding);
				}
			}
			else {
				int nameIndex = table.findMatchingName(field);

				/* <name> */
				if(nameIndex >= 0) {
					/* Do not pollute table with another instance which would have the same name */
					Encodings.encodeAsNeverIndexed(data, nameIndex, header.value, isHuffmanEncoding);
				}
				else {
					/* add one instance of an header with this specific name */
					Encodings.encodeAsNeverIndexed(data, field.nameBytes, header.value, isHuffmanEncoding);
				}
			}
		}

		/* </encode> */

		// THEN store (order is significant)
		table.add(header);

	}








}
