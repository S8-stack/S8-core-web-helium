package com.s8.core.web.helium.s3l.std.in;

import java.io.IOException;
import java.nio.ByteBuffer;


/**
 * 
 */
public interface Parsing {
	

	public final static int STOP = 0;

	public final static int MOVE_TO_NEXT_ACTION = 0b00000001;
	
	public final static int HAS_RECEIVED_PAYLOAD = 0b00000010;
	
	public final static int RECEIVE_NETWORK_BYTES = 0b00000100;
	
	
	
	/**
	 * 
	 * @param buffer
	 * @return true is action is completed
	 * @throws IOException 
	 */
	public abstract int parse(StdS3lInbound inbound, ByteBuffer networkBuffer) throws IOException;
	
	
	/**
	 * 
	 * @return
	 */
	public Parsing getNextAction();
	
	
}
