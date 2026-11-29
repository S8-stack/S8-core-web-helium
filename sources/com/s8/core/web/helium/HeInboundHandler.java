package com.s8.core.web.helium;

import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * Inbound part of the SSL_Endpoint
 * 
 * @author pc
 *
 */
public interface HeInboundHandler {

	
	
	

	/**
	 * 
	 */
	public abstract void onReinitializing();


	/**
	 * 
	 * @return
	 */
	public abstract int getRequiredInitialBufferCapacity();
	
	

	/**
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * <p>
	 * <b>Important notice</b>: ByteBuffer buffer (as retrieved by
	 * <code>getNetworkBuffer()</code> method) is passed in write mode state.
	 * </p>
	 *
	 * @param networkBuffer the network buffer
	 * @param resizer a handler to trigger resizing
	 * @throws IOException 
	 */
	public abstract void onReceived(ByteBuffer buffer);

	




	
}
