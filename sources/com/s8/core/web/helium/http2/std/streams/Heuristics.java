package com.s8.core.web.helium.http2.std.streams;

import com.s8.core.web.helium.http2.HTTP2_Method;
import com.s8.core.web.helium.http2.std.in.request.Http2Request;

class Heuristics {

	
	public static boolean isWaitingForData(Http2Request request) {
		HTTP2_Method method = request.getMethod();
		if(method==null) {
			return false;
		}
		else {
			//HTTP2_Method method = HTTP2_Method.get(methodHeaderValue);
			if(!method.isRequiringData) {
				return false;
			}
			else {
				if(request.getContentLength() > -1 || request.getContentType() != null) {
					return true;
				}
				else {
					return false;
				}
			}	
		}
	}
	
}
