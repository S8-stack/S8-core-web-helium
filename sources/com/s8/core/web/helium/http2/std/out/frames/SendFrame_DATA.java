package com.s8.core.web.helium.http2.std.out.frames;


import static com.s8.core.web.helium.http2.std.InternalMessage.*;

import java.nio.ByteBuffer;

import com.s8.base.io.bytes.linked.LinkedBytes;
import com.s8.core.web.helium.http2.frames.HTTP2_DATA_Frame;
import com.s8.core.web.helium.http2.std.H2ByteUtilities;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;

/**
 * <h1>6.1. DATA</h1>
 * <p>
 * DATA frames (type=0x0) convey arbitrary, variable-length sequences of octets
 * associated with a stream. One or more DATA frames are used, for instance, to
 * carry HTTP request or response payloads.
 * 
 * DATA frames MAY also contain padding. Padding can be added to DATA frames to
 * obscure the size of messages. Padding is a security feature; see Section
 * 10.7.
 * </p>
 * <pre>

  +---------------+
  |Pad Length? (8)|
  +---------------+-----------------------------------------------+
  |                            Data (*)                         ...
  +---------------------------------------------------------------+
  |                           Padding (*)                       ...
  +---------------------------------------------------------------+

                     Figure 6: DATA Frame Payload
 * 
 * </pre>
 * <p>
 * The DATA frame contains the following fields:
 * <ul>
 * <li>Pad Length: An 8-bit field containing the length of the frame padding in
 * units of octets. This field is conditional (as signified by a "?" in the
 * diagram) and is only present if the PADDED flag is set.
 * </li>
 * <li>Data: Application data. The amount of data is the remainder of the frame
 * payload after subtracting the length of the other fields that are present.
 * </li>
 * <li>Padding: Padding octets that contain no application semantic value.
 * Padding octets MUST be set to zero when sending. A receiver is not obligated
 * to verify padding but MAY treat non-zero padding as a connection error
 * (Section 5.4.1) of type PROTOCOL_ERROR.
 * </li>
 * </ul>
 * </p>
 * <p>
 * The DATA frame defines the following flags:
 * 
 * END_STREAM (0x1): When set, bit 0 indicates that this frame is the last that
 * the endpoint will send for the identified stream. Setting this flag causes
 * the stream to enter one of the "half- closed" states or the "closed" state
 * (Section 5.1).
 * 
 * PADDED (0x8): When set, bit 3 indicates that the Pad Length field and any
 * padding that it describes are present.
 * </p>
 * <p>
 * DATA frames MUST be associated with a stream. If a DATA frame is received
 * whose stream identifier field is 0x0, the recipient MUST respond with a
 * connection error (Section 5.4.1) of type PROTOCOL_ERROR.
 * 
 * DATA frames are subject to flow control and can only be sent when a stream is
 * in the "open" or "half-closed (remote)" state. The entire DATA frame payload
 * is included in flow control, including the Pad Length and Padding fields if
 * present. If a DATA frame is received whose stream is not in "open" or
 * "half-closed (local)" state, the recipient MUST respond with a stream error
 * (Section 5.4.2) of type STREAM_CLOSED.
 * 
 * The total number of padding octets is determined by the value of the Pad
 * Length field. If the length of the padding is the length of the frame payload
 * or greater, the recipient MUST treat this as a connection error (Section
 * 5.4.1) of type PROTOCOL_ERROR.
 * 
 * Note: A frame can be increased in size by one octet by including a Pad Length
 * field with a value of zero.
 * 
 * </p>
 *
 */
public class SendFrame_DATA extends SendFrame {


	private boolean isPadded = false;

	private int paddingLength = 0;



	/**
	 * When set, bit 0 indicates that this frame is the
	 * last that the endpoint will send for the identified stream.
	 * Setting this flag causes the stream to enter one of the "half-closed" 
	 * states or the "closed" state (Section 5.1).
	 */
	private boolean isEndOfStream;
	
	private LinkedBytes fragment;
	
	private boolean isPayloadSent = false;
	

	public SendFrame_DATA(Http2Outbound outbound, int streamIdentifier, LinkedBytes fragment, boolean isEndOfStream) {
		super(outbound, streamIdentifier);
		this.fragment = fragment;
		this.isEndOfStream = isEndOfStream;
	}
	
	
	public void setPadding(int paddingLength) {
		this.paddingLength = paddingLength;
		this.isPadded = true;
	}
	

	@Override
	public int getType() {
		return HTTP2_DATA_Frame.CODE;
	}

	
	@Override
	public void initializeHeader() {
		
		payloadLength = fragment.length;
		
		/* <flags> */
		flags = 0x00; // clear

		if(isEndOfStream) {
			flags |= 0x01;
		}

		/*
		 * When set, bit 3 indicates that the Pad Length field 
		 * and any padding that it describes are present.
		 */
		if(isPadded) {
			flags |= 0x08;
			payloadLength += (paddingLength + 1);
		}
		/* </flags> */
	}
	
	
	public final static int MIN = 2;


	@Override
	public int sendPayload(ByteBuffer buffer) {
		
		if(!isPayloadSent) {
			
			if(buffer.remaining() < payloadLength) { return STOP_AND_GET_MORE_BUFFER_SPACE; }
			
			/* <flow control> */
			if(streamIdentifier == Http2Stream.CONNECTION_LEVEL_ID && !outbound.flowControl.isSendingAllowed(payloadLength)) { 
					return STOP_ON_FLOW_CONTROL;
			}
			else if(streamIdentifier != Http2Stream.CONNECTION_LEVEL_ID){
				Http2Stream stream = outbound.connection.getStream(streamIdentifier);
				if(stream != null && !stream.outboundFlowControl.isSendingAllowed(payloadLength)) { return STOP_ON_FLOW_CONTROL; }
			}
			/* </flow control> */
			
			
			
			if(isPadded) {
				H2ByteUtilities.putUInt8(paddingLength, buffer);
			}
			
			/*
			 * public void setBytes(int index, byte[] bytes, int offset, int length) {
		for(int i=0; i<length; i++) {
			this.bytes[index+i] = bytes[offset+i];
		}
			 */
		
			buffer.put(fragment.bytes, fragment.offset, fragment.length);
			
			if(isPadded) { buffer.put(new byte[paddingLength]); }
			
			
			/* reporting to flow control */
			
			/* update value */
			if(streamIdentifier == Http2Stream.CONNECTION_LEVEL_ID) {
				outbound.flowControl.onSent(payloadLength);
			}
			else {
				Http2Stream stream = outbound.connection.getStream(streamIdentifier);
				if(stream != null) { stream.outboundFlowControl.onSent(payloadLength); }
			}
		}
		
		return MOVE_NEXT;
	}




}