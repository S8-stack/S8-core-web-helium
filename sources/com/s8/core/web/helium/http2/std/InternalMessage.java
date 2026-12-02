package com.s8.core.web.helium.http2.std;

public class InternalMessage {

	/**
	 * Keep running
	 */
	public final static int OK = 0x00;
	

	/**
	 * Keep running
	 */
	public final static int RUN_AGAIN = 0x02;
	
	
	/**
	 * Stop here with no more actions
	 */
	public final static int STOP = 0x08;
	

	/**
	 * We need to have more network bytes to perform the current action.
	 */
	public final static int STOP_AND_GET_MORE_NETWORK_BYTES = 0x11;
	
	

	/**
	 * We need to have more network bytes to perform the current action.
	 */
	public final static int STOP_AND_GET_MORE_BUFFER_SPACE = 0x12;
	
	/**
	 * Flow control enters the game..
	 * 
	 * because there is nothing to do until the window grows. The Rx layer flushes
	 * what is already in the buffer and goes quiet.
	 * 
	 * The wake-up comes from the inbound side. When the peer sends a WINDOW_UPDATE,
	 * ReceiveFrame_WINDOW_UPDATE calls stream.updateWindowSize(increment), which
	 * does flowControl.updateWindowSize(increment) and then
	 * connection.resumeSending(). That re-arms the Rx write interest, onSending
	 * runs again with the same reactFunc, the frame's header is already written
	 * (isHeaderSent), sendPayload repeats the window test, and if it now passes the
	 * payload goes out and the loop moves on.
	 */
	public final static int STOP_ON_FLOW_CONTROL = 0x16;
	
	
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
	
	
	
}
	

	
