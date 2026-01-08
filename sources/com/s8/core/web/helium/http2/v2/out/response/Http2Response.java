package com.s8.core.web.helium.http2.v2.out.response;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.streams.Http2Stream;
import com.s8.core.web.helium.http2.v2.trash.hpack.HPACK_Context;
/**
 * 
 * @author pc
 *
 */
public class Http2Response {
	
	
	private final List<Http2ResponseHeader> headers = new ArrayList<Http2ResponseHeader>();

	
	private HTTP2_Method method = null;

	
	private long contentLength = -1;
	

	private String contentType;
	

	public HTTP2_Method getMethod() {
		return method;
	}
	
	
	public long getContentLength() {
		return contentLength;
	}



	/**
	 * Inner mechanism field
	 */
	public Http2Stream stream;

	/**
	 * Inner mechanism field
	 */
	public HPACK_Context context; 




	/**
	 * content of the response
	 */
	private LinkedBytes dataFragmentHead, dataFragmentTail;

	/**
	 * 
	 * @param context
	 * @param streamIdentifier
	 */
	public Http2Response(HPACK_Context context, Http2Stream stream) {
		super();
		this.context = context;
		this.stream = stream;
	}




	/**
	 * 
	 * @param header
	 */
	public void setHeader(Http2ResponseHeader header) {
		
		if(header.field == Http2HeaderField.METHOD) { this.method = HTTP2_Method.get(header.value); }
		if(header.field == Http2HeaderField.CONTENT_LENGTH) { this.contentLength = Long.parseLong(header.value); } 
		if(header.field == Http2HeaderField.CONTENT_TYPE) { this.contentType = header.value; } 

		headers.add(header);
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
				if(contentLength > 0 || contentType!=null) {
					return true;
				}
				else {
					return false;
				}
			}	
		}
	}
	

	/**
	 * Fire the response
	 * @throws IOException 
	 */
	public void send() throws IOException {
		stream.sendMessage(this);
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

	
	public void onHeaders(Consumer<Http2ResponseHeader> consumer) {
		headers.forEach(consumer);
	}

	
	public Iterator<Http2ResponseHeader> getHeadersIterator(){
		return headers.iterator();
	}
	
	
	


	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();

		builder.append("HTTP2:{ stream-id="+stream.getIdentifier()+"\n");

		// <headers>
		headers.forEach(header -> builder.append("\t"+header+"\n"));
		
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
