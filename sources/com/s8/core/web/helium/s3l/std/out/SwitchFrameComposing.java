package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;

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


	@Override
	public int compose(StdS3lOutbound outbound, ByteBuffer networkBuffer) throws IOException {

		if(outbound.s3lBuffer.remaining() > 0) {

			if(outbound.sameKeyBytecount < StdS3lOutbound.MAX_BYTECOUNT_WITH_SAME_KEY) {
				next = new DataChunkFrameComposing();
			}
			else {
				outbound.sameKeyBytecount = 0; /* reset counter */
				next = new KeyRotationFrameComposing(outbound.generateNewKey());
			}
		}
		else {
			return STOP | WAIT_APPLICATION_BYTES;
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
