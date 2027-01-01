package com.s8.core.web.helium.http2.std.in.frames;

import com.s8.core.web.helium.http2.frames.HTTP2_FrameHeader;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.in.ReceiveFunction;

/**
 * 
 */
abstract class ReceiveFramePayload extends ReceiveFunction {



	/**
	 * [RFC-7540/4.1] from frame header parsing
	 * 
	 * The length of the frame payload expressed as an unsigned 24-bit integer. The
	 * 9 octets of the frame header are not included in this value.
	 */
	public final int payloadLength;

	
	
	/**
	 * Type: The 8-bit type of the frame. The frame type determines the format and
	 * semantics of the frame. Implementations MUST ignore and discard any frame
	 * that has a type that is unknown.
	 */
	public final int type;
	
	

	/**
	 * [RFC-7540/4.1] from frame header parsing
	 * 
	 * An 8-bit field reserved for boolean flags specific to the frame type. Flags
	 * are assigned semantics specific to the indicated frame type. Flags that have
	 * no defined semantics for a particular frame type MUST be ignored and MUST be
	 * left unset (0x0) when sending. -> interpreted later on.
	 * 
	 * 
	 * The semantics of this bit are undefined, and the bit MUST remain unset (0x0)
	 * when sending and MUST be ignored when receiving.
	 * 
	 * /boolean r = (bytes[4] & 0x80)==0x80;
	 */
	public final byte flags;
	
	
	

	/**
	 * [RFC-7540/4.1] from frame header parsing
	 * 
	 * A stream identifier (see Section 5.1.1) expressed as an unsigned 31-bit
	 * integer.
	 */
	public final int streamIdentifier;
	
	
	public ReceiveFramePayload(Http2Inbound inbound, HTTP2_FrameHeader header) {
		super(inbound);
		this.payloadLength = header.length;
		this.type = header.type;
		this.flags = header.flags;
		this.streamIdentifier = header.streamIdentifier;
	}

	/*
	 * We need to have a completely transferred block to start parsing (note: recopy
	 * has been preferred to full asynchronous code (with -for instance- states for
	 * each of the parsing steps), for the following reasons: <ul> <li> sake of code
	 * readability and simplicity</li> <li> by block recopy overhead is small</li>
	 * </ul>
	 */
	// return HTTP2_Error.NO_ERROR; // Shadock keeps pumping
	
	

	@Override
	public boolean isRequiringBytes() { return payloadLength > 0; }


	@Override
	public boolean isWithinFrame() { return true; }


	@Override
	public ReceiveFunction getNextFunction() {
		return new ReceiveFrameHeader(inbound);
	}
}
