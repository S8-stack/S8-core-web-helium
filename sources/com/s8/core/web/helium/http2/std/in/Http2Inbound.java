package com.s8.core.web.helium.http2.std.in;

import static com.s8.core.web.helium.http2.std.InternalMessage.MOVE_NEXT;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP;
import static com.s8.core.web.helium.http2.std.InternalMessage.STOP_AND_GET_MORE_NETWORK_BYTES;
import static com.s8.core.web.helium.http2.std.InternalMessage.THROW_ERROR;

import java.io.IOException;
import java.nio.ByteBuffer;

import com.s8.core.web.helium.HeInbound;
import com.s8.core.web.helium.HeInboundHandler;
import com.s8.core.web.helium.http2.Http2Configuration;
import com.s8.core.web.helium.http2.std.HTTP2_Error;
import com.s8.core.web.helium.http2.std.StdHttp2Connection;
import com.s8.core.web.helium.http2.std.in.frames.ReceiveFrameHeader;
import com.s8.core.web.helium.http2.std.in.hpack.HPACK_Decoder;
import com.s8.core.web.helium.http2.std.out.Http2Outbound;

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
	
	public final HPACK_Decoder decoder;
	
	
	private ReceiveFunction reactFunc;
	
	private boolean isVerbose;


	
	public Http2Inbound(String name, StdHttp2Connection connection, HeInbound sslInbound, Http2Configuration config) {
		super();
		this.connection = connection;
		this.sslInbound = sslInbound;
		
		this.settings = new InboundSettings(config.isHTTP2Verbose);
		this.decoder = new HPACK_Decoder(settings.getHeaderTableSize(), config.isHPACKVerbose);
		this.isVerbose = config.isHTTP2Verbose;
	}
	
	
	public void bindOutbound(Http2Outbound outbound) {
		this.outbound = outbound;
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
			while(isRunning && reactFunc!=null && buffer.hasRemaining()) {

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
					}
					isRunning = false;
					isAlive = false;
					connection.close();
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
			if(isAlive) { sslInbound.receive(); }
		}
		catch(Throwable throwable) {
			if(isVerbose) {
				throwable.printStackTrace();
			}
			connection.close();
		}
	}


	
	public boolean isVerbose() {
		return isVerbose;
	}
	

	public StdHttp2Connection getEndpoint() {
		return connection;
	}

	public void close() {
		connection.close();
	}


	@Override
	public int getRequiredInitialBufferCapacity() {
		return DEFAULT_BUFFER_CAPACITY;
	}


	@Override
	public void onRemotelyClosed() throws IOException {
		connection.close();
	}


	@Override
	public void onReceptionFailed(IOException exception) throws IOException {
		connection.close();
	}


	


}
