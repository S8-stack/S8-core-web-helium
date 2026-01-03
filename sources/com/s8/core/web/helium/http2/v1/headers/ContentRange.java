package com.s8.core.web.helium.http2.v1.headers;

import static com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderRefresh.ALWAYS_RENEWED;
import static com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderTarget.RESPONSE;

import com.s8.core.web.helium.http2.v1.messages.HTTP2_Message;

/**
 * @author pierreconvert
 */
public class ContentRange extends HTTP2_Header {

	public final static Prototype PROTOTYPE = new Prototype(
			0x27,
			new String[] { "content-range"}, 
			false,
			RESPONSE, 
			ALWAYS_RENEWED) {

		@Override
		public HTTP2_Header parse(String value) {
			return new ContentRange(value);
		}

		@Override
		public HTTP2_Header create() {
			return new ContentRange();
		}
		
		@Override
		public HTTP2_Header retrieve(HTTP2_Message message) {
			return message.contentRange;
		}
	};

	

	public String value;

	
	public ContentRange() {
		super();
	}
	
	public ContentRange(String value) {
		super();
		this.value = value;
	}

	@Override
	public void bind(HTTP2_Message message) {
		message.contentRange = this;
	}

	@Override
	public Prototype getPrototype() {
		return PROTOTYPE;
	}
	
	@Override
	public String getValue() {
		return value;
	}
	
	@Override
	public void setValue(String value) {
		this.value = value;
	}
	
}
