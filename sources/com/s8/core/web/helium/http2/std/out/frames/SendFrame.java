package com.s8.core.web.helium.http2.std.out.frames;

import static com.s8.core.web.helium.http2.std.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.out.OutboundOperation;


/** 
 * <h1>Frame Format</h1>
 * 
 * <p>
 * All frames begin with a fixed 9-octet header followed by a variable- length
 * payload.
 * 
 * <pre>
	    +-----------------------------------------------+
	    |                 Length (24)                   |
	    +---------------+---------------+---------------+
	    |   Type (8)    |   Flags (8)   |
	    +-+-------------+---------------+-------------------------------+
	    |R|                 Stream Identifier (31)                      |
	    +=+=============================================================+
	    |                   Frame Payload (0...)                      ...
	    +---------------------------------------------------------------+

	                          Figure 1: Frame Layout
 * 
 * </pre>
 * 
 * The fields of the frame header are defined as:
 * <ul>
 * <li><b>Length</b>: The length of the frame payload expressed as an unsigned 24-bit
 * integer. Values greater than 2^14 (16,384) MUST NOT be sent unless the
 * receiver has set a larger value for SETTINGS_MAX_FRAME_SIZE. The 9 octets 
 * of the frame header are not included in this value.
 * </li>
 * <li><b>Type</b>: The 8-bit type of the frame. The frame type determines the format and
 * semantics of the frame. Implementations MUST ignore and discard any frame
 * that has a type that is unknown.
 * </li>
 * <li><b>Flags</b>: An 8-bit field reserved for boolean flags specific to the frame type. 
 * Flags are assigned semantics specific to the indicated frame type. Flags that
 * have no defined semantics for a particular frame type MUST be ignored and
 * MUST be left unset (0x0) when sending.
 * </li>
 * <li><b>R</b>: A reserved 1-bit field. The semantics of this bit are undefined, and the
 * bit MUST remain unset (0x0) when sending and MUST be ignored when receiving.
 * </li>
 * <li><b>Stream Identifier</b>: A stream identifier (see Section 5.1.1) expressed as an
 * unsigned 31-bit integer. The value 0x0 is reserved for frames that are
 * associated with the connection as a whole as opposed to an individual stream.
 * </li>
 * </p>
 * @author pc
 * 
 */
public abstract class SendFrame extends OutboundOperation {



	public final int streamIdentifier;

	protected int payloadLength = 0;
	
	protected byte flags = 0x00;
	
	private boolean isHeaderSent = false;
	

	public SendFrame(Http2Outbound outbound, int streamIdentifier) {
		super(outbound);
		this.streamIdentifier = streamIdentifier;
	}
	
	

	/**
	 * 
	 * @return the code of the type of the frame to be sent
	 */
	public abstract int getType();
	
	
	public abstract void initializeHeader();


	/**
	 * Called before the header is written (possibly several times). Once it is
	 * written, the payload MUST follow.
	 * 
	 * @return OK for sending the frame, STOP_ON_FLOW_CONTROL for waiting, MOVE_NEXT
	 *         for skipping it
	 */
	protected int checkBeforeSending() { return OK; }
	


	@Override
	public int process(ByteBuffer buffer) {
		
		if(!isHeaderSent) {
			
			initializeHeader();
			
			/* nothing is written yet: last opportunity to wait or to give up */
			int result = checkBeforeSending();
			if(result != OK) { return result; }
			
			if(buffer.remaining() < HTTP2_FrameHeader.FRAME_HEADER_LENGTH) {
				return STOP_AND_GET_MORE_BUFFER_SPACE;
			}

			byte[] bytes = new byte[HTTP2_FrameHeader.FRAME_HEADER_LENGTH];

			// <length>
			H2ByteUtilities.setUInt24(payloadLength, bytes, 0);
			// </length>

			// <type>
			H2ByteUtilities.setUInt8(getType(), bytes, 3);
			// </type>

			// <flags>
			bytes[4] = (byte) flags;
			// </flags>

			// <r>
			// nothing to do
			// </r>

			// <stream-identifier>
			H2ByteUtilities.setUInt31(streamIdentifier, bytes, 5);
			// </stream-identifier>
			
			
			buffer.put(bytes);

			isHeaderSent = true;
		}
		
		return sendPayload(buffer);
	}


	/**
	 * Handle payload writing to the buffer
	 * @param buffer
	 * @return
	 */
	public abstract int sendPayload(ByteBuffer buffer);





}
