package com.s8.core.web.helium.http2.v2.in.request;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.v2.out.response.Http2Response;
import com.s8.core.web.helium.http2.v2.streams.Http2Stream;
import com.s8.core.web.helium.http2.v2.trash.hpack.HPACK_Context;

public class Http2Request {



	public final List<Http2RequestHeader> headers = new ArrayList<Http2RequestHeader>();

	/* <automatically parsed headers> */
	public String path;

	private HTTP2_Method method = null;

	public String authority;

	//public String authorisation;	
	private long contentLength = -1;
	private String contentType;

	/* </automatically parsed headers> */


	public HTTP2_Method getMethod() {
		return method;
	}


	public long getContentLength() {
		return contentLength;
	}



	/**
	 * Inner mechanism field
	 */
	public final Http2Stream stream;

	/**
	 * Inner mechanism field
	 */
	public final HPACK_Context context; 




	/**
	 * content of the response
	 */
	private LinkedBytes dataFragmentHead, dataFragmentTail;

	/**
	 * 
	 * @param context
	 * @param streamIdentifier
	 */
	public Http2Request(HPACK_Context context, Http2Stream stream) {
		super();
		this.context = context;
		this.stream = stream;
	}


	public Http2Response respond() {
		return new Http2Response(context, stream);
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



	public boolean isWaitingForData() {
		if(method==null) {
			return false;
		}
		else {
			//HTTP2_Method method = HTTP2_Method.get(methodHeaderValue);
			if(!method.isRequiringData) {
				return false;
			}
			else {
				if(contentLength > -1 || contentType!=null) {
					return true;
				}
				else {
					return false;
				}
			}	
		}
	}




	/**
	 * Append data fragment and move tail to the <b>actual</b> end of chain.
	 * @param fragment
	 */
	public void appendDataFragment(LinkedBytes fragment) {
		if(dataFragmentTail!=null) {
			dataFragmentTail.next = fragment;
			LinkedBytes newTail = dataFragmentTail;
			while(newTail!=null) {
				newTail = newTail.next;
			}
			dataFragmentTail = newTail;
		}
		else if(fragment!=null){
			dataFragmentHead = fragment;
			LinkedBytes newTail = fragment;
			while(newTail!=null) {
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
