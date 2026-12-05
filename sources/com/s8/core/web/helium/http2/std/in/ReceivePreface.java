package com.s8.core.web.helium.http2.std.in;

import static com.s8.core.web.helium.http2.std.InternalMessage.*;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.HTTP2_Preface;
import com.s8.core.web.helium.http2.HTTP2_Protocol;
import com.s8.core.web.helium.http2.frames.HTTP2_SETTINGS_Frame;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.in.frames.ReceiveFrameHeader;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.DEBUG;


/**
 * 
 * The client connection preface starts with a sequence of 24 octets, which in
 * hex notation is:
 * 
 * 0x505249202a20485454502f322e300d0a0d0a534d0d0a0d0a
 * 
 * That is, the connection preface starts with the string "PRI *
 * HTTP/2.0\r\n\r\nSM\r\n\r\n"."
 * 
 * @author pc
 *
 */
class ReceivePreface extends ReceiveFunction {

	
	private boolean isReceived = false;
	private int position = 0;

	
	public ReceivePreface(Http2Inbound inbound) {
		super(inbound);
	}


	@Override
	public int read(ByteBuffer buffer) {
		
		
		if(!isReceived) {
		
			int retrievableBytecount = Math.min(HTTP2_Protocol.PREFACE_LENGTH - position, buffer.remaining());
			byte[] bytes = new byte[retrievableBytecount];
			buffer.get(bytes);
			
			for(int i=0; i<retrievableBytecount; i++) {
				if(bytes[i] != HTTP2_Preface.BYTES[position + i]) {
					
					/*
					 * Clients and servers MUST treat an invalid connection preface as a connection
					 * error (Section 5.4.1) of type PROTOCOL_ERROR. A GOAWAY frame (Section 6.8)
					 * MAY be omitted in this case, since an invalid preface indicates that the peer
					 * is not using HTTP/2.
					 */
					return THROW_ERROR | ( HTTP2_Error.PROTOCOL_ERROR << 8);
				}
			}
			
			position += retrievableBytecount;
			
			if(position >= HTTP2_Protocol.PREFACE_LENGTH) {
				
				if(inbound.isVerbose()) {
					System.out.println("[HTTP2] Preface received!!");
					LOG.record(DEBUG, ReceivePreface.class, null, "HTTP2", "Preface received!!");
				}
				
				isReceived = true;
			}
		}
		
		return isReceived ? MOVE_NEXT : RUN_AGAIN;
	}


	@Override
	public ReceiveFunction getNextFunction() throws IOException {

		/*
		 * [RFC 7540] This sequence MUST be followed by a SETTINGS frame (Section 6.5),
		 * which MAY be empty
		 */
		return new ReceiveFrameHeader(inbound, HTTP2_SETTINGS_Frame.CODE);
	}

}
