package com.s8.core.web.helium.http2.v2.trash.hpack;

import com.s8.core.web.helium.http2.v2.arch.headers.Http2Header;

public abstract class HPACK_HeaderEntry {

	public abstract int getIndex();

	public abstract Http2Header getHeader();

	/**
	 * code for easy mapping of header entry
	 * @return
	 */
	public int getCode() {
		return getHeader().getField().code;
	}
	
	/**
	 * next entry in bucket chain
	 */
	public HPACK_HeaderEntry next;

	/**
	 * next entry in bucket chain
	 */
	public HPACK_HeaderEntry previous;


	public void relink() {
		if(previous!=null) {
			previous.next = next;
		}
		if(next!=null) {
			next.previous = previous;
		}
	}
}
