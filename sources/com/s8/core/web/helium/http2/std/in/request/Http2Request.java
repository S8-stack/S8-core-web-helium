package com.s8.core.web.helium.http2.std.in.request;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.out.response.Http2Response;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

public class Http2Request {



	public final List<Http2RequestHeader> headers = new ArrayList<Http2RequestHeader>();

	/* <automatically parsed headers> 
	public String path;

	private HTTP2_Method method = null;

	public String authority;

	//public String authorisation;	
	private long contentLength = -1;
	private String contentType;

	 </automatically parsed headers> */




	/**
	 * Inner mechanism field
	 */
	public final Http2Stream stream;


	/**
	 * content of the response
	 */
	private LinkedBytes dataFragmentHead, dataFragmentTail;

	/**
	 * 
	 * @param context
	 * @param streamIdentifier
	 */
	public Http2Request(Http2Stream stream) {
		super();
		this.stream = stream;
	}


	public Http2Response respond() {
		return new Http2Response(stream);
	}



	/**
	 * 
	 * @param header
	 */
	public void setHeader(Http2RequestHeader header) {	
		headers.add(header);
	}


	public String concataneMatchingHeaderValues(String name) {
		if(name != null) {
			byte[] nameBytes = name.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.ISO_8859_1);
			int n = headers.size();
			Http2RequestHeader header;

			StringBuilder builder = null;
			for(int i = 0; i<n; i++) {
				if((header = headers.get(i)).matchName(nameBytes)) {
					if(builder != null) {
						builder.append(',');
					}
					else {
						builder = new StringBuilder();
					}
					builder.append(header.value);
				}
			}
			return builder != null ? builder.toString() : null;
		}
		return null;
	}
	
	public List<String> getHeaderValues(String name) {
		if(name != null) {
			byte[] nameBytes = name.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.ISO_8859_1);
			int n = headers.size();
			Http2RequestHeader header;

			List<String> values = null;
			for(int i = 0; i<n; i++) {
				if((header = headers.get(i)).matchName(nameBytes)) {
					if(values == null) { values = new ArrayList<String>(); }
					values.add(header.value);
				}
			}
			return values;
		}
		return null;
	}


	public String getFirstMatchingHeaderValue(String name) {
		return name != null ? 
				getFirstMatchingHeaderValue(name.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.ISO_8859_1)) : 
					null;
	}
	
	public String getFirstMatchingHeaderValue(Http2HeaderField field) {
		return field != null ? getFirstMatchingHeaderValue(field.nameBytes) : null;
	}


	public String getFirstMatchingHeaderValue(byte[] nameBytes) {
		if(nameBytes != null) {
			int n = headers.size();
			Http2RequestHeader header;
			for(int i = 0; i<n; i++) {
				if((header = headers.get(i)).matchName(nameBytes)) { return header.value; }
			}
		}
		return null;
	}

	
	




	/**
	 * Append data fragment and move tail to the <b>actual</b> end of chain.
	 * @param fragment
	 */
	public void appendDataFragment(LinkedBytes fragment) {
		if(fragment!=null && dataFragmentTail!=null) {
			dataFragmentTail.next = fragment;
			LinkedBytes newTail = dataFragmentTail;
			while(newTail.next!=null) {
				newTail = newTail.next;
			}
			dataFragmentTail = newTail;
		}
		else if(fragment!=null){
			dataFragmentHead = fragment;
			LinkedBytes newTail = fragment;
			while(newTail.next!=null) {
				newTail = newTail.next;
			}
			dataFragmentTail = newTail;
		}
	}

	public LinkedBytes getDataFragmentHead() {
		return dataFragmentHead;
	}


	public void onHeaders(Consumer<Http2RequestHeader> consumer) {
		headers.forEach(consumer);
	}

	
	public String getPath() { return getFirstMatchingHeaderValue(Http2HeaderField.PATH); }

	
	public HTTP2_Method getMethod() {
		return HTTP2_Method.get(getFirstMatchingHeaderValue(Http2HeaderField.METHOD));
	}
	
	
	public int getContentLength() {
		String value = getFirstMatchingHeaderValue(Http2HeaderField.CONTENT_LENGTH);
		return value != null ? Integer.parseInt(value) : -1;
	}
	
	public String getContentType() {
		return getFirstMatchingHeaderValue(Http2HeaderField.CONTENT_TYPE);
	}

	



	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();

		builder.append("HTTP2:{ stream-id="+stream.getIdentifier()+"\n");

		// <headers>
		for(Http2RequestHeader header : headers) {
			builder.append("\t"+header+"\n");
		}

		// </headers>

		// <payload>
		builder.append("\n\tContent: ");
		if(getDataFragmentHead()!=null) {
			builder.append("--has content--\n");
		}
		else {
			builder.append("--no content--\n");
		}
		// </payload>
		builder.append("}");
		return builder.toString();
	}

}
