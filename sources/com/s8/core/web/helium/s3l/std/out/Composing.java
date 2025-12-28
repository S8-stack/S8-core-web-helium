package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;


/**
 * 
 */
public interface Composing {
	


	public final static int STOP = 0;

	public final static int MOVE_TO_NEXT_ACTION = 0b00000001;

	public final static int WAIT_APPLICATION_BYTES = 0b00000010;
	
	public final static int SEND_NETWORK_BYTES = 0b000000100;
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return true is action is completed
	 * @throws IOException 
	 */
	public abstract int compose(StdS3lOutbound outbound, ByteBuffer networkBuffer) throws IOException;
	
	
	/**
	 * 
	 * @return
	 */
	public Composing getNextAction();
	
	
}
