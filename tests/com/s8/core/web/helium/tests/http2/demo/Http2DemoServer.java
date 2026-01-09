package com.s8.core.web.helium.tests.http2.demo;

import java.io.IOException;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Server;
import com.s8.core.web.helium.http2.v2.Http2ConnectionControllerV2;
import com.s8.core.web.helium.http2.v2.arch.headers.Http2HeaderField;
import com.s8.core.web.helium.http2.v2.in.request.Http2Request;
import com.s8.core.web.helium.http2.v2.out.response.Http2Response;

public class Http2DemoServer {
	
	public static void main(String[] args) throws Exception {
		
		
		SiliconEngine siliconEngine = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		siliconEngine.start();
		

		HeWebConfiguration serverConfig = HeWebConfiguration.loadConfig("config/http2/server_config.xml");
		
		
		HTTP2_Server server = new HTTP2_Server(serverConfig) {
			
			@Override
			public SiliconEngine getSiliconEngine() {
				return siliconEngine;
			}
			
			@Override
			public Http2ConnectionControllerV2 createHttp2Controller() {
				return new Http2ConnectionControllerV2() {
					
					@Override
					public void onMessageReceived(Http2Request request) {

						String page = "<!DOCTYPE html>\n"
								+ "<html>\n"
								+ "<head>\n"
								+ "    <title>Hello World</title>\n"
								+ "</head>\n"
								+ "<body>\n"
								+ "    <h1>Hello World!</h1>\n"
								+ "</body>\n"
								+ "</html>";
						
						byte[] bytes = page.getBytes();
						
						Http2Response response = request.respond();
						
						
						response.appendHeader(Http2HeaderField.STATUS, "200");
						response.appendHeader(Http2HeaderField.CONTENT_TYPE, "text/html");
						response.appendHeader(Http2HeaderField.CONTENT_LENGTH, Integer.toString(bytes.length));
						
						response.appendDataFragment(new LinkedBytes(bytes));
						
						
						try {
							response.send();
						} catch (IOException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
						
						
						
						System.out.println("[Demo server] : " + request);
					}
					
					@Override
					public void onBound() {
						// TODO Auto-generated method stub
						
					}
					
					@Override
					public void initialize() {
						// TODO Auto-generated method stub
						
					}
				};
			}
		};
		
		server.start();
		
		
	}

}
