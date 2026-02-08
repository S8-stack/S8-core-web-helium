/**
 * 
 * @author pierreconvert
 *
 */

import com.s8.core.web.helium.S8CoreWebHelium;
import com.s8.meta.env.modular.S8ModuleDescriptor;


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
	
	exports com.s8.core.web.helium.http1;
	exports com.s8.core.web.helium.http1.headers;
	exports com.s8.core.web.helium.http1.lines;
	exports com.s8.core.web.helium.http1.messages;
	exports com.s8.core.web.helium.http1.pre;
	
	exports com.s8.core.web.helium.http2;
	
	exports com.s8.core.web.helium.http2.v1;
	exports com.s8.core.web.helium.http2.v1.in;
	exports com.s8.core.web.helium.http2.v1.out;
	exports com.s8.core.web.helium.http2.v1.frames;
	exports com.s8.core.web.helium.http2.v1.headers;
	exports com.s8.core.web.helium.http2.v1.hpack;
	exports com.s8.core.web.helium.http2.v1.messages;
	exports com.s8.core.web.helium.http2.v1.settings;
	exports com.s8.core.web.helium.http2.v1.streams;
	exports com.s8.core.web.helium.http2.v1.bytes;
	

	exports com.s8.core.web.helium.http2.v2;
	exports com.s8.core.web.helium.http2.v2.streams;

	exports com.s8.core.web.helium.http2.v2.arch.frames;
	exports com.s8.core.web.helium.http2.v2.arch.headers;
	exports com.s8.core.web.helium.http2.v2.arch.hpack;
	exports com.s8.core.web.helium.http2.v2.arch.settings;
	
	exports com.s8.core.web.helium.http2.v2.in;
	exports com.s8.core.web.helium.http2.v2.in.frames;
	exports com.s8.core.web.helium.http2.v2.in.hpack;
	exports com.s8.core.web.helium.http2.v2.in.request;
	
	exports com.s8.core.web.helium.http2.v2.out;
	exports com.s8.core.web.helium.http2.v2.out.frames;
	exports com.s8.core.web.helium.http2.v2.out.hpack;
	exports com.s8.core.web.helium.http2.v2.out.response;
	
	

	requires transitive com.s8.meta.env;
	requires transitive com.s8.meta.api;
	requires transitive com.s8.base.io.bytes;
	requires transitive com.s8.base.io.xml;
	requires transitive com.s8.base.io.files;
	
	requires transitive com.s8.core.arch.silicon;
	
	
}