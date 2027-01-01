package com.s8.core.web.helium.http1.pre;

import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeConnection;
import com.s8.core.web.helium.HeEndpoint;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http1.HTTP1_Server;
import com.s8.core.web.helium.http1.Http1Connection;
import com.s8.core.web.helium.http1.Http1ConnectionController;
import com.s8.core.web.helium.http1.headers.ContentLength;
import com.s8.core.web.helium.http1.headers.ContentType;
import com.s8.core.web.helium.http1.headers.Location;
import com.s8.core.web.helium.http1.headers.MIME_Type;
import com.s8.core.web.helium.http1.messages.HTTP1_Request;
import com.s8.core.web.helium.http1.messages.HTTP1_Response;
import com.s8.core.web.helium.rx.std.StdRxServer;


/**
 * 
 * @author pierreconvert
 *
 */
public class HTTP1_Redirection extends HTTP1_Server {

	
	
	private String redirectionAddress;

	
	public HTTP1_Redirection(HeEndpoint endpoint, HeWebConfiguration configuration, String redirectionAddress) {
		super(endpoint, configuration);
		this.redirectionAddress = redirectionAddress;
	}

	@Override
	public Http1Connection createRxController(HeConnection rxConnection) {
		Http1Connection http1Connection = super.createRxController(rxConnection);
		http1Connection.bind(new H1Connection());
		return http1Connection;
	}


	public class H1Connection extends Http1ConnectionController {

		public H1Connection() {
			super();
		}
		
		@Override
		public void initialize() {
		}

		@Override
		public void onReceivedRequest(HTTP1_Request request) {
		
			HTTP1_Response response = new HTTP1_Response();
			
			if(request.line.path.equals("/toto.html")) {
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
				
				response.line.statusCode = 200;
				response.line.statusText = "OK";
				response.contentType = new ContentType(MIME_Type.TEXT_HTML);
				response.contentLength = new ContentLength(bytes.length);
				response.body = bytes;
			}
			else {

				response.line.statusCode = 301;
				response.line.statusText = "Moved Permanently";
				response.location = new Location(redirectionAddress);
				response.contentLength = new ContentLength(0);
			}
			
			

			connection.push(response);	
		}
	}




	
	public static void main(String[] args) throws Exception {
		HeWebConfiguration config = HeWebConfiguration.createDefault();
		StdRxServer rxServer = new StdRxServer(SiliconEngine.startBasic(), config);
		HTTP1_Redirection server = new HTTP1_Redirection(rxServer, config, "https://google.com/index.html");
		server.start();
	}



}
