package com.s8.core.web.helium.http2.v1.headers;

import static com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderRefresh.ALWAYS_RENEWED;
import static com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderTarget.REQUEST;

import com.s8.core.web.helium.http2.v1.messages.HTTP2_Message;


/**
 * 
 * @author pierre convert
 * 
 */
public class Refresh extends HTTP2_Header {

	public final static Prototype PROTOTYPE = new Prototype(
			0x52,
			new String[] { "refresh" }, 
			false,
			REQUEST, 
			ALWAYS_RENEWED) {

		@Override
		public HTTP2_Header parse(String value) {
			return new Refresh(value);
		}

		@Override
		public HTTP2_Header create() {
			return new Refresh();
		}
		
		@Override
		public HTTP2_Header retrieve(HTTP2_Message message) {
			return message.refresh;
		}
	};

	
	public String value;

	public Refresh() {
		super();
	}
	
	public Refresh(String value) {
		super();
		this.value = value;
	}

	@Override
	public void bind(HTTP2_Message message) {
		message.refresh = this;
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
