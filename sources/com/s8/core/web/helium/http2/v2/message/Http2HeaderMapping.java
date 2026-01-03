package com.s8.core.web.helium.http2.v2.message;


import java.util.HashMap;
import java.util.Map;

/**
 * 
 * @author pc
 *
 */
public class Http2HeaderMapping {


	private Map<String, Http2HeaderField> map;

	/**
	 * 
	 * @param isVerbose
	 */
	public Http2HeaderMapping() {
		super();
		
		HashMap<String, Http2HeaderField> mutableMap = new HashMap<String, Http2HeaderField>();
		for(Http2HeaderField field : Http2HeaderPresets.FIELDS) {
			for(String name : field.names) {
				mutableMap.put(name, field);	
			}
		}
		map = Map.copyOf(mutableMap);
	}




	/**
	 * Always return a header
	 * @param name
	 * @return
	 */
	public Http2HeaderField get(String name) {
		Http2HeaderField type = map.get(name);
		if(type!=null) {
			return type;
		}
		else {
			return new Http2HeaderField(
					0xf0,
					new String[] { name, name.toLowerCase() }, 
					false,
					HTTP2_HeaderTarget.GENERAL, 
					HTTP2_HeaderRefresh.ALWAYS_RENEWED);
		}
	}

}
