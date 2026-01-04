package com.s8.core.web.helium.http2.v2.out;

import java.nio.ByteBuffer;

/**
 * Inspired by <code>QxIOReactive</code>
 * 
 * @author pc
 *
 */
abstract class SendFunction {
	

	/**
	 * Keep running
	 */
	public final static int RUN_AGAIN = 0x00;
	
	
	/**
	 * Stop here with no more actions
	 */
	public final static int STOP = 0x08;
	

	/**
	 * We need to have more network bytes to perform the current action.
	 */
	public final static int STOP_AND_GET_MORE_BUFFER_SPACE = 0x12;
	
	
	/**
	 * Move to next action
	 */
	public final static int MOVE_NEXT = 0x24;
	
	/**
	 * Need to have frame consumed
	 */
	public final static int THROW_ERROR = 0x57;
	

	/**
	 * Need to have frame consumed
	 */
	public final static int SUB_ACTION_SUCCESSFUL = 0x62;

	public final Http2Outbound outbound;
	
	
	

	public SendFunction(Http2Outbound outbound) {
		super();
		this.outbound = outbound;
	}

	/**
	 * 
	 * @param buffer the byte buffer to be consumed
	 * @return the next ReactiveFunction to be play
	 */
	public abstract int write(ByteBuffer buffer);

	
}
