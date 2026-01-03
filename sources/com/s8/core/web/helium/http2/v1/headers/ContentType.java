package com.s8.core.web.helium.http2.v1.headers;

import static com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderRefresh.FEW_STATES;
import static com.s8.core.web.helium.http2.v1.headers.HTTP2_HeaderTarget.ENTITY;

import com.s8.base.io.files.mime.MimeType;
import com.s8.core.web.helium.http2.v1.messages.HTTP2_Message;

/**
 * 
 * @author pierreconvert
 */
public class ContentType extends HTTP2_Header {

	public final static Prototype PROTOTYPE = new Prototype(
			0x28,
			new String[] { "content-type"}, 
			false,
			ENTITY, 
			FEW_STATES) {

		@Override
		public HTTP2_Header parse(String value) {
			return new ContentType(value);
		}

		@Override
		public HTTP2_Header create() {
			return new ContentType();
		}
		
		@Override
		public HTTP2_Header retrieve(HTTP2_Message message) {
			return message.contentType;
		}
	};

	
	
	public MimeType type;

	public String template;

	
	public ContentType() {
		super();
	}
	
	public ContentType(String template) {
		super();
		this.template = template;
		this.type = MimeType.get(template);	
	}
	
	public ContentType(MimeType type) {
		super();
		this.template = type.template;
		this.type = type;	
	}
	
	
	public void set(MimeType type) {
		this.type = type;
		this.template = type.template;
	}

	@Override
	public void bind(HTTP2_Message message) {
		message.contentType = this;
	}

	@Override
	public Prototype getPrototype() {
		return PROTOTYPE;
	}
	
	@Override
	public String getValue() {
		return template;
	}
	
	@Override
	public void setValue(String template) {
		this.template = template;
		this.type = MimeType.get(template);
	}
}
