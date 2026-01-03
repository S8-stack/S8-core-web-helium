package com.s8.core.web.helium.http2.v2.message;

import com.s8.core.web.helium.http2.v1.messages.HTTP2_Message;
import com.s8.core.web.helium.http2.v2.message.headers.Accept;
import com.s8.core.web.helium.http2.v2.message.headers.AcceptCharset;
import com.s8.core.web.helium.http2.v2.message.headers.AcceptEncoding;
import com.s8.core.web.helium.http2.v2.message.headers.AcceptLanguage;
import com.s8.core.web.helium.http2.v2.message.headers.AcceptRanges;
import com.s8.core.web.helium.http2.v2.message.headers.AccessControlAllowOrigin;
import com.s8.core.web.helium.http2.v2.message.headers.Age;
import com.s8.core.web.helium.http2.v2.message.headers.Allow;
import com.s8.core.web.helium.http2.v2.message.headers.Authority;
import com.s8.core.web.helium.http2.v2.message.headers.Authorization;
import com.s8.core.web.helium.http2.v2.message.headers.CacheControl;
import com.s8.core.web.helium.http2.v2.message.headers.Connection;
import com.s8.core.web.helium.http2.v2.message.headers.ContentDisposition;
import com.s8.core.web.helium.http2.v2.message.headers.ContentEncoding;
import com.s8.core.web.helium.http2.v2.message.headers.ContentLanguage;
import com.s8.core.web.helium.http2.v2.message.headers.ContentLength;
import com.s8.core.web.helium.http2.v2.message.headers.ContentLocation;
import com.s8.core.web.helium.http2.v2.message.headers.ContentRange;
import com.s8.core.web.helium.http2.v2.message.headers.ContentType;
import com.s8.core.web.helium.http2.v2.message.headers.Cookie;
import com.s8.core.web.helium.http2.v2.message.headers.Date;
import com.s8.core.web.helium.http2.v2.message.headers.ETag;
import com.s8.core.web.helium.http2.v2.message.headers.Expect;
import com.s8.core.web.helium.http2.v2.message.headers.Expires;
import com.s8.core.web.helium.http2.v2.message.headers.From;
import com.s8.core.web.helium.http2.v2.message.headers.Host;
import com.s8.core.web.helium.http2.v2.message.headers.IfMatch;
import com.s8.core.web.helium.http2.v2.message.headers.IfModifiedSince;
import com.s8.core.web.helium.http2.v2.message.headers.IfNoneMatch;
import com.s8.core.web.helium.http2.v2.message.headers.IfRange;
import com.s8.core.web.helium.http2.v2.message.headers.IfUnmodifiedSince;
import com.s8.core.web.helium.http2.v2.message.headers.LastModified;
import com.s8.core.web.helium.http2.v2.message.headers.Link;
import com.s8.core.web.helium.http2.v2.message.headers.Location;
import com.s8.core.web.helium.http2.v2.message.headers.MaxForwards;
import com.s8.core.web.helium.http2.v2.message.headers.Method;
import com.s8.core.web.helium.http2.v2.message.headers.Path;
import com.s8.core.web.helium.http2.v2.message.headers.Pragma;
import com.s8.core.web.helium.http2.v2.message.headers.ProxyAuthenticate;
import com.s8.core.web.helium.http2.v2.message.headers.ProxyAuthorization;
import com.s8.core.web.helium.http2.v2.message.headers.Range;
import com.s8.core.web.helium.http2.v2.message.headers.Referer;
import com.s8.core.web.helium.http2.v2.message.headers.Refresh;
import com.s8.core.web.helium.http2.v2.message.headers.RetryAfter;
import com.s8.core.web.helium.http2.v2.message.headers.Scheme;
import com.s8.core.web.helium.http2.v2.message.headers.Server;
import com.s8.core.web.helium.http2.v2.message.headers.SetCookie;
import com.s8.core.web.helium.http2.v2.message.headers.Status;
import com.s8.core.web.helium.http2.v2.message.headers.StrictTransportSecurity;
import com.s8.core.web.helium.http2.v2.message.headers.Unmapped;
import com.s8.core.web.helium.http2.v2.message.headers.UpgradeInsecureRequest;
import com.s8.core.web.helium.http2.v2.message.headers.UserAgent;
import com.s8.core.web.helium.http2.v2.message.headers.Vary;
import com.s8.core.web.helium.http2.v2.message.headers.Via;
import com.s8.core.web.helium.http2.v2.message.headers.WWW_Authenticate;
import com.s8.core.web.helium.http2.v2.message.headers.XSpecial;

/**
 * 
 * @author pc
 *
 */
public abstract class Http2Header {
	
	public final static Http2HeaderMapping MAPPING = new Http2HeaderMapping();

	
	
	public Http2HeaderField field;
	
	public String value;
	
	
	public abstract void bind(HTTP2_Message message);
	
	
	public abstract Prototype getPrototype();
	
	//public String value;

	//public HTTP2_Header previous, next;
	
	
	public Http2Header() {
		super();
	}
	

	
	
	//public abstract boolean isPseudo();
		
	//public abstract HTTP2_HeaderTarget getTarget();
	
	//public abstract HTTP2_HeaderRefresh getBehavior();
	
	
	/**
	 * 
	 * @param name
	 * @return true if header name is the same as argument
	 */
	public boolean hasName(String name) {
		return getPrototype().names[0].equals(name);
	}
	
	/**
	 * 
	 * @param name
	 * @return true if header name is the same as argument
	 */
	public boolean isValueEqualTo(String value) {
		if(getValue()!=null) {
			return getValue().equals(value);
		}
		else {
			return false;
		}
	}

	
	
	/**
	 * 
	 * @return header name
	 */
	public String getName() {
		return getPrototype().getPreferredName();
	}
	
	public abstract String getValue();
	
	public abstract void setValue(String string);
	

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append(getName());
		builder.append(": ");
		builder.append(getValue());
		return builder.toString();
	}
	
	
	/*
	public void pop() {
		if(previous!=null) {
			previous.next = next;
		}
		if(next!=null) {
			next.previous = previous;
		}
	}
	*/


	/**
	 * 
	 * @return
	 */
	public int getCode() {
		return getPrototype().code;
	}


	

}
