/**
 * 
 * @author pierreconvert
 *
 */

import com.s8.api.meta.S8ModuleDescriptor;
import com.s8.core.web.helium.S8CoreWebHelium;


@S8ModuleDescriptor(def = S8CoreWebHelium.class)
module com.s8.core.web.helium {
	

	exports com.s8.core.web.helium;
	
	exports com.s8.core.web.helium.rx;
	exports com.s8.core.web.helium.rx.std;
	
	exports com.s8.core.web.helium.ssl;
	exports com.s8.core.web.helium.ssl.in;
	exports com.s8.core.web.helium.ssl.out;
	exports com.s8.core.web.helium.ssl.std;
	

	exports com.s8.core.web.helium.s3l;
	exports com.s8.core.web.helium.s3l.std;
	exports com.s8.core.web.helium.s3l.std.in;
	exports com.s8.core.web.helium.s3l.std.out;

	exports com.s8.core.web.helium.http;
	
	exports com.s8.core.web.helium.http1;
	exports com.s8.core.web.helium.http1.headers;
	exports com.s8.core.web.helium.http1.lines;
	exports com.s8.core.web.helium.http1.messages;
	exports com.s8.core.web.helium.http1.pre;
	
	exports com.s8.core.web.helium.http2;
	exports com.s8.core.web.helium.http2.client;
	exports com.s8.core.web.helium.http2.router;
	
	/* un-encrypted pass-through layer (LAN links, e.g. router -> target) */
	exports com.s8.core.web.helium.plain;
	
	exports com.s8.core.web.helium.http2.std;
	exports com.s8.core.web.helium.http2.std.streams;

	exports com.s8.core.web.helium.http2.frames;
	exports com.s8.core.web.helium.http2.headers;
	exports com.s8.core.web.helium.http2.std.utilities.hpack;
	exports com.s8.core.web.helium.http2.settings;
	
	exports com.s8.core.web.helium.http2.std.in;
	exports com.s8.core.web.helium.http2.std.in.frames;
	exports com.s8.core.web.helium.http2.std.in.hpack;
	exports com.s8.core.web.helium.http2.std.in.request;
	
	exports com.s8.core.web.helium.http2.std.out;
	exports com.s8.core.web.helium.http2.std.out.frames;
	exports com.s8.core.web.helium.http2.std.out.hpack;
	exports com.s8.core.web.helium.http2.std.out.response;
	
	

	requires transitive com.s8.api;
	
	requires transitive com.s8.base.io.bytes;
	requires transitive com.s8.base.io.xml;
	requires transitive com.s8.base.io.files;
	
	requires transitive com.s8.core.arch.silicon;
	requires java.management;
	
	
}