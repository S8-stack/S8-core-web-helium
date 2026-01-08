package com.s8.core.web.helium.http2.v2.messages;


import java.util.HashMap;
import java.util.Map;

import com.s8.core.web.helium.http2.v2.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.out.response.Http2HeaderIndexing;
import com.s8.core.web.helium.http2.v2.out.response.HttpHeaderTarget;

/**
 * 
 * @author pc
 *
 */
public class Http2HeaderMapping {


	private final Map<String, Http2HeaderField> map;

	/**
	 * 
	 * @param isVerbose
	 */
	public Http2HeaderMapping() {
		super();
		
		HashMap<String, Http2HeaderField> mutableMap = new HashMap<String, Http2HeaderField>();
		for(Http2HeaderField field : Http2HeaderPresets.FIELDS) { mutableMap.put(field.name, field); }
		map = Map.copyOf(mutableMap);
	}




	/**
	 * Always return a header
	 * @param name
	 * @return
	 */
	public Http2HeaderField get(String name) {
		Http2HeaderField field = map.get(name);
		if(field!=null) {
			return field;
		}
		else {
			return new Http2HeaderField(0xf0, name, false,
					HttpHeaderTarget.GENERAL, 
					Http2HeaderIndexing.NOT_INDEXED);
		}
	}

}
