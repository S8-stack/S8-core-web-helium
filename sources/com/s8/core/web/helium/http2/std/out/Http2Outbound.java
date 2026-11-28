package com.s8.core.web.helium.http2.std.out;


import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_BUFFER_SPACE;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_ON_FLOW_CONTROL;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.s8.core.web.helium.HeByteBufferInfo;
import com.s8.core.web.helium.HeOutbound;
import com.s8.core.web.helium.HeOutboundHandler;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.settings.Http2ArchSettings;
import com.s8.core.web.helium.http2.settings.Http2SettingsEntry;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.in.Http2Inbound;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_PING;
import com.s8.core.web.helium.http2.std.out.frames.SendFrame_SETTINGS;
import com.s8.core.web.helium.http2.std.out.hpack.HPACK_Encoder;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;


/**
 * 
 */
public class Http2Outbound implements HeOutbound, HeOutboundHandler {

	public final StdHttp2Connection connection;


	/** direct cache of the othe side of the connection (managed by connection) */
	private Http2Inbound inbound;
	
	final HeOutbound rxOutbound;
	
	/**
	 * inbound settings represent the settings of this endpoint
	 */
	public Http2ArchSettings settings;

	public final HPACK_Encoder encoder;
	

	private boolean isVerbose;

	private OutboundOperation reactFunc;

	private final Queue<OutboundOperation> queue;


	public final OutboundFlowControl flowControl;

	public Http2Outbound(String name, StdHttp2Connection connection, HeOutbound outbound, Http2Configuration config) {
		super();
		this.connection = connection;
		this.rxOutbound = outbound;
		
		this.settings = new OutboundSettings(config.isHTTP2Verbose);
		this.flowControl = new OutboundFlowControl(Http2Stream.CONNECTION_LEVEL_ID, settings.getInitialWindowSize(), config.isHTTP2Verbose);
		this.encoder = new HPACK_Encoder(settings.getHeaderTableSize(), config.isHuffmanEncoding, config.isHPACKVerbose);
		
		this.isVerbose = config.isHTTP2Verbose;
		/*
		 * Lock free queue implementing Atomic control new algos
		 */
		queue = new ConcurrentLinkedQueue<>();
	}

	
	public void bindInbound(Http2Inbound inbound) {
		this.inbound = inbound;
	}
	
	
	public Http2Inbound getInbound() {
		return inbound;
	}

	public void initialize() {

		if (!connection.isServerSide()) {
			reactFunc = new SendPreface(this);
		}
		

		/* Initialize connection by sending SETTINGS Frame */
			/*
			 * Mac browser is behaving like this: INITIAL_WINDOW_SIZE is now set to 65535
			 * MAX_CONCURRENT_STREAMS is now set to 100
			 */

			/**
			 * In HTTP/2 (RFC 7540 / RFC 9113), the initial SETTINGS frame sent by each
			 * endpoint as part of the connection preface (or immediately after) is a
			 * connection-level frame.
			 * 
			 * It uses a stream identifier of 0. Stream ID 0 is reserved exclusively for
			 * frames that apply to the entire connection (e.g., SETTINGS, PING, GOAWAY,
			 * WINDOW_UPDATE on the connection).
			 */
			pushOp(SendFrame_SETTINGS.transmit(this, Http2Stream.CONNECTION_LEVEL_ID, 
					new Http2SettingsEntry[] {
							new Http2SettingsEntry(0x4, settings.getInitialWindowSize()), 
							new Http2SettingsEntry(0x3, settings.getMaxConcurrentStreams()) }));
		
	}




	public boolean isVerbose() {
		return isVerbose;
	}


	/* (Was supposed to be called by SSL layer) - never really used
	@Override
	public void onReinitializing() {
		initialize();
	}
	*/

	@Override
	public void onSending(ByteBuffer buffer) {
		try {
			// fresh new start!!

			boolean isRunning = true;

			/* initialize if required, or keep previously run function which has not been exhausted */
			if(reactFunc == null) { reactFunc = queue.poll(); }

			// boolean DEBUG_bundled = true;
			while (isRunning && reactFunc != null && buffer.hasRemaining() /* && DEBUG_bundled */) {

				/* react func */
				int result = reactFunc.process(buffer);

				switch(result & 0xff) {

				case MOVE_NEXT : {
					reactFunc = queue.poll();
					isRunning = true;
				} break;

				case STOP : { isRunning = false; } break;

				case STOP_AND_GET_MORE_BUFFER_SPACE : { 
					isRunning = false;
					connection.resumeSending();
				} break;
				
				case STOP_ON_FLOW_CONTROL : { 
					isRunning = false;
				} break;

				case THROW_ERROR : {
					if (isVerbose) {
						String message = HTTP2_Error.read(result >> 8);
						System.out.println("[HTTP2_Outbound] failed on HTTP2 error: " + message);
					}
					isRunning = false;
					connection.close();
				} break;

				}


				// DEBUG_bundled = false;
			}
			if (isVerbose) {
				//System.out.println("[HTTP2_Outbound] flush......");
			}

		} catch (Throwable throwable) {
			if (isVerbose) {
				throwable.printStackTrace();
			}
			connection.close();
		}
	}






	/**
	 * 
	 * @param frame
	 */
	public void pushOp(OutboundOperation frame) {
		queue.add(frame);

		// notify that there is data to be sent and start asynchronously
		connection.resumeSending();
	}

	
	/**
	 * Send a PING Frame
	 * @param streamIdentifier
	 * @param isAcknoledging
	 * @param data
	 */
	public void sendFrame_PING(int streamIdentifier, boolean isAcknoledging, byte[] data) {
		pushOp(new SendFrame_PING(this, streamIdentifier, isAcknoledging, data));
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		/* no specifications */
		return -1;
	}


	@Override
	public void onSent(int nBytesWritten) {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void onRemotelyClosed() {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void onFailed(IOException exception) {
		// TODO Auto-generated method stub
		
	}


	@Override
	public String getName() {
		// TODO Auto-generated method stub
		return null;
	}


	@Override
	public ByteBuffer getBuffer() {
		// TODO Auto-generated method stub
		return null;
	}


	@Override
	public int getBufferPosition() {
		// TODO Auto-generated method stub
		return 0;
	}


	@Override
	public HeByteBufferInfo getBufferInfo() {
		// TODO Auto-generated method stub
		return null;
	}


	@Override
	public String composeBufferInfo() {
		// TODO Auto-generated method stub
		return null;
	}


	@Override
	public void increaseNetworkBufferCapacity(int nc) {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void send() {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void flush() {
		// TODO Auto-generated method stub
		
	}



}
