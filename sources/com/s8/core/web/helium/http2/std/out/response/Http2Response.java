package com.s8.core.web.helium.http2.std.out.response;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.base.io.files.mime.MimeType;
import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.http.HTTP_Status;
import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;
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
	public Http2Response(Http2Stream stream) {
		super();
		this.stream = stream;
	}


	
	public void appendHeader(Http2HeaderField field, String value) {
		appendHeader(new Http2ResponseHeader(field, value));
	}


	/**
	 * 
	 * @param header
	 */
	public void appendHeader(Http2ResponseHeader header) {
		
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
	public void send() {
		try {
			stream.sendMessage(this);
		} 
		catch (IOException e) {
			e.printStackTrace();
			LOG.record(EXCEPTION, Http2Response.class, null, "HTTP2_Response", "Failed to send response", LOG.format(e));
			stream.connection.onHttp2InitiatedClosure(HeEvent.HTTP2_OutBOUND_IO_FAILED);
		}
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


	/*
	 * Utilities
	 */
	
	public void setStatus(HTTP_Status status) {
		if(status != null) { appendHeader(Http2HeaderField.STATUS, Integer.toString(status.code)); }
	}
	
	public void setContentType(MimeType type) {
		if(type != null) { appendHeader(Http2HeaderField.CONTENT_TYPE, type.template); }
	}
	
	public void setContentLength(long length) {
		if(length >= 0) { appendHeader(Http2HeaderField.CONTENT_LENGTH, Long.toString(length)); }
	}
	



}
