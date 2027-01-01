package com.s8.core.web.helium;


/**
 * 
 */
public enum HeEvent {
	
	
	NONE,

	
	
	RX_READ_FAILED,

	RX_WRITE_FAILED,
	
	RX_CONNECT_FAILED,

	RX_REMOTELY_CLOSED,

	RX_ENDPOINT_SHUT_DOWN,

	/** an upper layer failed unexpectedly while processing this connection */
	RX_HANDLER_FAILED,

	/** the peer did not complete what it started in time */
	RX_TIMED_OUT,
	
	
	SSL_CLOSE_NOTIFIED,
	
	SSL_ENGINE_EXCEPTION,
	
	SSL_RUNTIME_EXCEPTION,

	
	S3D_IO_FAILED,
	
	
	
	HTTP2_CLIENT_INITIATED_CLOSURE,
	
	HTTP2_PROTOCOL_GOAWAY,

	HTTP2_INBOUND_IO_FAILED,

	HTTP2_OutBOUND_IO_FAILED,
	
	
	
	
	

}
