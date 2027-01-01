package com.s8.core.web.helium.http2.std.in;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.OK;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;

import com.s8.core.web.helium.HeEvent;
import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.in.frames.ReceiveFrameHeader;
import com.s8.core.web.helium.http2.std.in.hpack.HPACK_Decoder;
import com.s8.core.web.helium.http2.std.in.request.Http2RequestHeader;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;
import com.s8.core.web.helium.http2.std.streams.Http2Stream;
import com.s8.core.web.helium.http2.std.utilities.hpack.HPACK_Data;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.EXCEPTION;

public class Http2Inbound implements HeInboundHandler {
	

	/**
	 * Default network buffer capacity for the Http2 layer.
	 * Typical required NETWORK_INPUT_STARTING_CAPACITY is 16709. Instead, we add 
	 * security margin up to: 2^14+2^10 = 17408.
	 * And we finally settled at: 
	 */
	public final static int DEFAULT_BUFFER_CAPACITY = 17408;
	
	

	public final StdHttp2Connection connection;
	
	
	/** direct cache of the other side of the connection (managed by connection) */
	private Http2Outbound outbound;
	
	
	private final HeInbound sslInbound;
	

	/**
	 * inbound settings represent the settings of the other endpoint
	 */
	public final InboundSettings settings;


	/**
	 * Connection level flow control handler
	 */
	public final InboundFlowControlHandler flowControl;
	
	public final HPACK_Decoder decoder;
	
	
	private ReceiveFunction reactFunc;


	private final int maxHeaderListSize;

	/**
	 * Header block being received: HEADERS, then any number of CONTINUATION. It is
	 * decoded once complete, because a header can be cut anywhere. Null if none.
	 */
	private ByteArrayOutputStream headerBlock;

	private int headerBlockStreamIdentifier;

	private boolean isHeaderBlockEndingStream;

	private boolean isVerbose;


	
	public Http2Inbound(String name, StdHttp2Connection connection, HeInbound sslInbound, Http2Configuration config) {
		super();
		this.connection = connection;
		this.sslInbound = sslInbound;
		
		this.settings = new InboundSettings(config.isHTTP2Verbose);
		this.flowControl = new InboundFlowControlHandler(Http2Stream.CONNECTION_LEVEL_ID, settings.getInitialWindowSize(), config.isHTTP2Verbose);
		
		this.decoder = new HPACK_Decoder(settings.getHeaderTableSize(), config.isHPACKVerbose);
		this.maxHeaderListSize = config.maxHeaderListSize;
		this.isVerbose = config.isHTTP2Verbose;
	}
	
	
	public void bindOutbound(Http2Outbound outbound) {
		this.outbound = outbound;
		this.flowControl.bindOutbound(outbound);
	}
	
	
	public Http2Outbound getOutbound() {
		return outbound;
	}
	
	
	
	
	/**
	 * 
	 * @param handledConnection
	 */
	/*
	public void bind(HTTP2_Connection connection) {

		// Rx
		rxBind(connection);
		
		// SSL
		//ssl_bind(connection);
		
		// HTTP2
		HTTP2_bind(connection);
	}
	*/


	
	public void initialize() {
		if(connection.isServerSide()) {
			reactFunc = new ReceivePreface(this);
		}
		else {
			reactFunc = new ReceiveFrameHeader(this);
		}
	}
	


	@Override
	public void onReinitializing() {
		initialize();
	}

	
	@Override
	public void onReceived(ByteBuffer buffer) {

		boolean isRunning = true;

		/* false once a protocol error closed the connection: no re-arm then */
		boolean isAlive = true;
		try {
			while(isRunning && reactFunc!=null && (buffer.hasRemaining() || !reactFunc.isRequiringBytes())) {

				int result = reactFunc.read(buffer);

				switch(result & 0xff) {


				case MOVE_NEXT : {
					reactFunc = reactFunc.getNextFunction();
				} break;

				case STOP : {
					isRunning = false;
				} break;

				case STOP_AND_GET_MORE_NETWORK_BYTES : {
					isRunning = false;
				} break;

				case THROW_ERROR : {
					if(isVerbose) {
						System.out.println("[HTTP2 Inbound] Failed due to : "+HTTP2_Error.read(result >> 8));
						LOG.record(EXCEPTION, Http2Inbound.class, null, "HTTP2 Inbound", "Failed due to : "+HTTP2_Error.read(result >> 8));
					}
					isRunning = false;
					isAlive = false;
					connection.onHttp2InitiatedClosure(HeEvent.HTTP2_INBOUND_IO_FAILED);
				} break;

				}
			}

			/*
			 * Re-arm the underlying layer (pull model: the Rx inbound clears its RECEIVE
			 * need before delivering). This must happen whatever stopped the loop, not
			 * only on STOP_AND_GET_MORE_NETWORK_BYTES: when the delivered bytes end
			 * exactly on a frame boundary the loop exits on an empty buffer right after
			 * MOVE_NEXT, and without this call the connection never reads again (seen
			 * on a target that received a lone preface + SETTINGS).
			 */
			if(isAlive) {
				connection.updateTimeout(buffer.hasRemaining() || headerBlock != null || (reactFunc != null && reactFunc.isWithinFrame()));
				sslInbound.receive();
			}
		}
		catch(Exception exception) {
			if(isVerbose) {
				exception.printStackTrace();
				LOG.record(EXCEPTION, Http2Inbound.class, null, "HTTP2 Inbound", LOG.format(exception));
			}
			connection.onHttp2InitiatedClosure(HeEvent.HTTP2_INBOUND_IO_FAILED);
		}
		catch(Error error) {
			if(isVerbose) {
				error.printStackTrace();
				LOG.record(EXCEPTION, Http2Inbound.class, null, "HTTP2 Inbound", LOG.format(error));
			}
			connection.onHttp2InitiatedClosure(HeEvent.HTTP2_INBOUND_IO_FAILED);
		}
	}


	
	/* <header-block> */

	public boolean isHeaderBlockOpen() {
		return headerBlock != null;
	}


	/**
	 * @return OK or an error
	 */
	public int openHeaderBlock(int streamIdentifier, byte[] bytes, int offset, int length, 
			boolean isEndOfHeaders, boolean isEndOfStream) throws IOException {
		headerBlock = new ByteArrayOutputStream(length);
		headerBlockStreamIdentifier = streamIdentifier;
		isHeaderBlockEndingStream = isEndOfStream;
		return appendToHeaderBlock(streamIdentifier, bytes, offset, length, isEndOfHeaders);
	}


	/**
	 * @return OK or an error
	 */
	public int appendToHeaderBlock(int streamIdentifier, byte[] bytes, int offset, int length, 
			boolean isEndOfHeaders) throws IOException {

		if(headerBlock == null || streamIdentifier != headerBlockStreamIdentifier) {
			return THROW_ERROR | (HTTP2_Error.PROTOCOL_ERROR << 8);
		}
		if(length > maxHeaderListSize - headerBlock.size()) {
			return THROW_ERROR | (HTTP2_Error.ENHANCE_YOUR_CALM << 8);
		}
		headerBlock.write(bytes, offset, length);

		if(!isEndOfHeaders) { return OK; }

		byte[] block = headerBlock.toByteArray();
		headerBlock = null;
		List<Http2RequestHeader> headers = decoder.decode(new HPACK_Data(block), maxHeaderListSize);
		return connection.onHeadersReceived(streamIdentifier, headers, isHeaderBlockEndingStream);
	}

	/* </header-block> */


	public boolean isVerbose() {
		return isVerbose;
	}
	

	public StdHttp2Connection getEndpoint() {
		return connection;
	}

	public void close(HeEvent event) {
		connection.onHttp2InitiatedClosure(event);
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		return DEFAULT_BUFFER_CAPACITY;
	}


	

	


}
