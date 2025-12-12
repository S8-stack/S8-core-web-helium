package com.s8.core.web.helium.s3l.std.out;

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
public class FrameHeaderParsing implements Parsing {


	
	private int properties;

	
	private Parsing next;


	@Override
	public int parse(StdS3lInbound inbound, ByteBuffer networkBuffer) throws IOException {

		int networkBufferRemaining = networkBuffer.remaining();

		/* we already know network buffer is not containing enough bytes to read a full frame */
		if(networkBufferRemaining < 2) { 
			return STOP_AND_RECEIVE_NETWORK_BYTES;
		}

		int typeCode = networkBuffer.get();
		switch(typeCode) {
		case S3lProtocol.DATA_CHUNK_FRAME_TYPE_CODE : next = new DataChunkFrameParsing(); break;
		case S3lProtocol.KEY_ROTATION_FRAME_TYPE_CODE : next = new KeyRotationFrameParsing(); break;
		default : throw new IOException("Invalid frame type code");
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
