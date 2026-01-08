package com.s8.core.web.helium.http2.v2.out.frames;


import static com.s8.core.web.helium.http2.v2.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.core.web.helium.http2.v2.H2ByteUtilities;
import com.s8.core.web.helium.http2.v2.arch.frames.HTTP2_PRIORITY_Frame;
import com.s8.core.web.helium.http2.v2.out.Http2Outbound;


/**
 * 
 * <h1>6.3. PRIORITY</h1>
 * 
 * <p>
 * The PRIORITY frame (type=0x2) specifies the sender-advised priority of a
 * stream (Section 5.3). It can be sent in any stream state, including idle or
 * closed streams.
 * </p>
 * 
 * <pre>

    +-+-------------------------------------------------------------+
    |E|                  Stream Dependency (31)                     |
    +-+-------------+-----------------------------------------------+
    |   Weight (8)  |
    +-+-------------+

                     Figure 8: PRIORITY Frame Payload
 * 
 * </pre>
 * <p>
 * 
 * The payload of a PRIORITY frame contains the following fields:
 * 
 * E: A single-bit flag indicating that the stream dependency is exclusive (see
 * Section 5.3).
 * 
 * Stream Dependency: A 31-bit stream identifier for the stream that this stream
 * depends on (see Section 5.3).
 * 
 * Weight: An unsigned 8-bit integer representing a priority weight for the
 * stream (see Section 5.3). Add one to the value to obtain a weight between 1
 * and 256.
 * 
 * The PRIORITY frame does not define any flags.
 * 
 * The PRIORITY frame always identifies a stream. If a PRIORITY frame is
 * received with a stream identifier of 0x0, the recipient MUST respond with a
 * connection error (Section 5.4.1) of type PROTOCOL_ERROR.
 * 
 * The PRIORITY frame can be sent on a stream in any state, though it cannot be
 * sent between consecutive frames that comprise a single header block (Section
 * 4.3). Note that this frame could arrive after processing or frame sending has
 * completed, which would cause it to have no effect on the identified stream.
 * For a stream that is in the "half-closed (remote)" or "closed" state, this
 * frame can only affect processing of the identified stream and its dependent
 * streams; it does not affect frame transmission on that stream.
 * 
 * The PRIORITY frame can be sent for a stream in the "idle" or "closed" state.
 * This allows for the reprioritization of a group of dependent streams by
 * altering the priority of an unused or closed parent stream.
 * 
 * A PRIORITY frame with a length other than 5 octets MUST be treated as a
 * stream error (Section 5.4.2) of type FRAME_SIZE_ERROR.
 * </p>
 * 
 * @author pc
 *
 */
public class SendFrame_PRIORITY extends SendFrame {


	/**
	 * indicating that the stream dependency is exclusive (see Section 5.3).
	 */
	public final boolean isStreamDependencyExclusive;


	/**
	 * identifier for the stream that this stream depends on (see Section 5.3).
	 */
	public final int dependencyStreamIdentifier;

	/**
	 * Representing a priority weight for the stream (see Section 5.3). 
	 * .
	 */
	public final int weight;


	private boolean isPayloadSent = false;

	/**
	 * 
	 * @param outbound
	 * @param streamIdentifier
	 */
	public SendFrame_PRIORITY(Http2Outbound outbound, boolean isStreamDependencyExclusive, int dependencyStreamIdentifier, int weight) {
		/*
		 *  The PRIORITY frame always identifies a stream. If a PRIORITY frame
		 *  is received with a stream identifier of 0x0, the recipient MUST
		 *  respond with a connection error (Section 5.4.1) of type
		 *  PROTOCOL_ERROR.
		 */
		super(outbound, 0x0);
		
		/* properties */
		this.isStreamDependencyExclusive = isStreamDependencyExclusive;
		this.dependencyStreamIdentifier = dependencyStreamIdentifier;
		this.weight = weight;
	}
	

	@Override
	public int getType() {
		return HTTP2_PRIORITY_Frame.CODE;
	}


	@Override
	public void initializeHeader() {
		/*
		 * A PRIORITY frame with a length other than 5 octets MUST be treated as
		 * a stream error (Section 5.4.2) of type FRAME_SIZE_ERROR.
		 */
		payloadLength = HTTP2_PRIORITY_Frame.PAYLOAD_LENGTH;
		
		flags = (byte) 0x00;
	}



	@Override
	public int sendPayload(ByteBuffer buffer) {
		if(!isPayloadSent) {
			
			if(buffer.remaining() < HTTP2_PRIORITY_Frame.PAYLOAD_LENGTH) {
				return STOP_AND_GET_MORE_BUFFER_SPACE;
			}
			
			byte[] bytes = new byte[HTTP2_PRIORITY_Frame.PAYLOAD_LENGTH];
			
			H2ByteUtilities.setUInt31(dependencyStreamIdentifier, bytes, 0);
			if(isStreamDependencyExclusive) { bytes[0] |= 0b10000000; }
			
			H2ByteUtilities.setUInt8(weight, bytes, 4);
			
			isPayloadSent = true;
		}
		return MOVE_NEXT;
	}



}
