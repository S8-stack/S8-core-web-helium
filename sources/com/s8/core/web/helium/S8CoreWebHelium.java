package com.s8.core.web.helium;

import com.s8.api.S8;
import com.s8.api.meta.S8Module;

/**
 * 
 */
public class S8CoreWebHelium {

	public final static S8Module MODULE = S8.MODULE_FACTORY.create("S8/S8-core-web-helium", S8CoreWebHelium.class, _ -> {
		//params.setWebSources("S8-core-bohr-atom");
	});
}
