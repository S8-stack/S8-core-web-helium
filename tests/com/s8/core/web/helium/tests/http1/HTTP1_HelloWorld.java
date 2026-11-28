package com.s8.core.web.helium.tests.http1;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http1.HTTP1_Server;
import com.s8.core.web.helium.http1.Http1ConnectionController;
import com.s8.core.web.helium.http1.headers.ContentLength;
import com.s8.core.web.helium.http1.headers.ContentType;
import com.s8.core.web.helium.http1.headers.MIME_Type;
import com.s8.core.web.helium.http1.headers.TransferEncoding;
import com.s8.core.web.helium.http1.messages.HTTP1_Request;
import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.std.StdRxServer;

public class HTTP1_HelloWorld {

	
	public static class H1Server extends HTTP1_Server {
		
		public H1Server(SiliconEngine ng, HeWebConfiguration configuration) {
			super(new StdRxServer(ng, configuration), configuration);
		}

		public Http1ConnectionController createController() {
			return new H1Connection();
		}
	}
	
	public static class H1Connection extends Http1ConnectionController {

		public H1Connection(){
			super();
		}
		

		@Override
		public void initialize() {
			
		}

		@Override
		public void onReceivedRequest(HTTP1_Request request) {
			byte[] bytes = ("<!DOCTYPE html>\n"
					+ "<html lang=\"en\">\n"
					+ "\n"
					+ "    <head>\n"
					+ "        <meta charset=\"UTF-8\">\n"
					+ "        <title>Hello!</title>\n"
					+ "    </head>\n"
					+ "\n"
					+ "    <body>\n"
					+ "        <h1>Hello World!</h1>\n"
					+ "        <p>This is a simple paragraph.</p>\n"
					+ "    </body>\n"
					+ "\n"
					+ "</html>").getBytes();
			
			HTTP1_Response response = new HTTP1_Response();
			response.line.statusCode = 200;
			response.line.statusText = "OK";
			response.contentType = new ContentType(MIME_Type.TEXT_HTML);
			response.contentLength = new ContentLength(bytes.length);
			response.transferEncoding = new TransferEncoding("identity");
			
			response.body = bytes;
			
			//name=Joe%20User&request=Send%20me%20one%20of%20your%20catalogue
			
			connection.push(response);	
		}

	}
	
	public static void main(String[] args) throws Exception {
		SiliconConfiguration appConfig = new SiliconConfiguration();
		SiliconEngine ng = new SiliconEngine(appConfig);
		ng.start();
		
		HeWebConfiguration configuration = HeWebConfiguration.createDefault();
		H1Server server = new H1Server(ng, configuration);
		server.start();
	}

}
