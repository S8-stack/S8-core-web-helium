package com.s8.core.web.helium.s3l.std.in;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.s3l.S3lProtocol;

/**
 * 
 * 
 * 
 * S3l = Symmetric Secure Socket Layer
 * 
 * +--------+--------------+
 * | type   | properties   |
 * +--------+--------------+
 * ↑                   
 * position 0
 * 
 * 
 * 
 * 
 */
public class SwitchFrameParsing implements Parsing {


	
	private int properties;
	
	private Parsing next;

	private boolean isParsed = false;

	@Override
	public int parse(StdS3lInbound inbound, ByteBuffer networkBuffer) throws IOException {

		int networkBufferRemaining = networkBuffer.remaining();

		if(!isParsed) {
			/* we already know network buffer is not containing enough bytes to read a full frame */
			if(networkBufferRemaining < 2) { 
				return STOP | RECEIVE_NETWORK_BYTES;
			}
			
			
			/* <type> */
			int typeCode = networkBuffer.get();
			switch(typeCode) {
			case S3lProtocol.DATA_CHUNK_FRAME_TYPE_CODE : next = new DataChunkFrameParsing(); break;
			case S3lProtocol.KEY_ROTATION_FRAME_TYPE_CODE : next = new KeyRotationFrameParsing(); break;
			default : 
				throw new IOException("Invalid frame type code: "+typeCode);
			}
			/* </type> */


			/* <properties> */
			properties = (int) networkBuffer.get();
			/* </properties> */
			
			isParsed = true;
		}
		
		return MOVE_TO_NEXT_ACTION;
	}


	@Override
	public Parsing getNextAction() {
		return next;
	}


	public int getProperties() {
		return properties;
	}

	

}
