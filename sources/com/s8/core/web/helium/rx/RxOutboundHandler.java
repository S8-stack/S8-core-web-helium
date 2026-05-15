package com.s8.core.web.helium.rx;

import java.io.IOException;


/**
 * <h1>IOReactive</h1>
 * <p>
 * Based on the "don't call us, we'll call you" principle. 
 * Namely, use this class by overriding this method and supply 
 * bytes when required.
 * </p>
 * <p>
 * Note that is the responsability of the application to flip/clear/compact buffer
 * </p>
 * @author pc
 *
 */
public abstract class RxOutboundHandler {


	
	public final RxOutbound rxOutbound;
	
	
	
	public RxOutboundHandler(RxOutbound rxOutbound) {
		super();
		this.rxOutbound = rxOutbound;
	}


	public abstract int getRequiredInitialNetworkBufferCapacity();
	

	/**
	 * 
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * <p>
	 * Callback function for write.
	 * </p>
	 * 
	 * @param networkBuffer
	 * 
	 * @return a flag indicating if the above layer (implementing this method) is
	 *         requesting another write after this one. Typical reasons for
	 *         requesting such an additional write are:
	 *         <ul>
	 *         <li>We are in ever writing mode (for instance: streaming client)</li>
	 *         <li>The data to be transmitted have not successfully been entirely
	 *         written to the buffer, so need another buffer to write
	 *         remaining.</li>
	 *         </ul>
	 * @throws IOException 
	 */
	public abstract void onPreSending() throws IOException;

	/**
	 * 
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * <p>
	 * Callback function when write to socket channel has occured
	 * </p>
	 * 
	 * @throws IOException 
	 */
	public abstract void onPostSending(int nBytesWritten) throws IOException;


	/**
	 * 
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * Callback when has been remotely closed
	 * 
	 * @return
	 */
	public abstract void onRemotelyClosed();


	/**
	 * 
	 * /!\ ENDPOINT OPERATED, for thread safety reasons
	 * 
	 * Callback when failed
	 * @param exception
	 * @throws IOException 
	 */
	public abstract void onFailed(IOException exception);



	

}
