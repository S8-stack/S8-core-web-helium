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
public class SwitchFrameComposing implements Composing {



	private int properties;

	private Composing next;

	private boolean isComposed = false;

	@Override
	public int compose(StdS3lOutbound outbound, ByteBuffer networkBuffer) throws IOException {

		if(!isComposed) {
			if(outbound.s3lBuffer.remaining() > 0) {
				
				if(networkBuffer.remaining() < 2) { return SEND_NETWORK_BYTES; }
				
				/* send properties */
				properties = 0;
				networkBuffer.put((byte) properties);
				
				/* choose next frame type */
				int typeCode = 0;
				if(outbound.sameKeyBytecount < StdS3lOutbound.MAX_PACKET_SIZE_WITH_SAME_KEY) {
					typeCode = S3lProtocol.DATA_CHUNK_FRAME_TYPE_CODE;
					next = new DataChunkFrameComposing();
				}
				else {
					typeCode = S3lProtocol.KEY_ROTATION_FRAME_TYPE_CODE;
					outbound.sameKeyBytecount = 0; /* reset counter */
					next = new KeyRotationFrameComposing(outbound.generateNewKey());
				}
				networkBuffer.put((byte) typeCode);
			}
			else {
				return STOP | WAIT_APPLICATION_BYTES;
			}
			isComposed = true;
		}
		return MOVE_TO_NEXT_ACTION;
	}


	@Override
	public Composing getNextAction() {
		return next;
	}


	public int getProperties() {
		return properties;
	}



}
