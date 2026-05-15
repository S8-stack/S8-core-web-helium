package com.s8.core.web.helium.http2.std;


/**
 * <h1>HTTP2 Errors</h1>
 * <p>[RFC 7540 / 7. Error Codes]</p>
 * <p>
 *  Error codes are 32-bit fields that are used in RST_STREAM and GOAWAY frames to convey 
 *  the reasons for the stream or connection error. Error codes share a common code space. 
 *  Some error codes apply only to either streams or the entire connection and have no 
 *  defined semantics in the other context.
 *  </p>
 *  <p>
 *  Unknown or unsupported error codes MUST NOT trigger any special behavior. These MAY 
 *  be treated by an implementation as being equivalent to INTERNAL_ERROR.
 *  </p>
 * @author pc
 *
 */
public class HTTP2_Error {

	/**
	 * The associated condition is not a result of an error. 
	 * For example, a GOAWAY might include this code to indicate 
	 * graceful shutdown of a connection.
	 */
	public final static int NO_ERROR = 0x0;


	/**
	 * The endpoint detected an unspecific protocol error. 
	 * This error is for use when a more specific error code is not available.
	 */
	public final static int PROTOCOL_ERROR = 0x1;


	/**
	 * The endpoint encountered an unexpected internal error.
	 */
	public final static int INTERNAL_ERROR = 0x2;


	/**
	 * The endpoint detected that its peer violated the flow-control protocol.
	 */
	public final static int FLOW_CONTROL_ERROR = 0x3;


	/**
	 * The endpoint sent a SETTINGS frame but did not receive a response in a 
	 * timely manner. See Section 6.5.3 ("Settings Synchronization").
	 */
	public final static int SETTINGS_TIMEOUT = 0x4;


	/**
	 * The endpoint received a frame after a stream was half-closed.
	 */
	public final static int STREAM_CLOSED = 0x5;


	/**
	 * The endpoint received a frame with an invalid size.
	 */
	public final static int FRAME_SIZE_ERROR = 0x6;

	/**
	 * The endpoint refused the stream prior to performing any application 
	 * processing (see Section 8.1.4 for details).
	 */
	public final static int REFUSED_STREAM = 0x7;

	/**
	 * Used by the endpoint to indicate that the stream is no longer needed.
	 */
	public final static int CANCEL = 0x8;


	/**
	 * The endpoint is unable to maintain the header compression context for the connection.
	 */
	public final static int COMPRESSION_ERROR = 0x9;


	/**
	 * The connection established in response to a CONNECT request (Section 8.3) was 
	 * reset or abnormally closed.
	 */
	public final static int CONNECT_ERROR = 0xa;


	/**
	 * The endpoint detected that its peer is exhibiting a behavior that might be 
	 * generating excessive load.
	 */
	public final static int ENHANCE_YOUR_CALM = 0xb;


	/**
	 * The underlying transport has properties that do not meet minimum security 
	 * requirements (see Section 9.2).
	 */
	public final static int INADEQUATE_SECURITY = 0xc;


	/**
	 * The endpoint requires that HTTP/1.1 be used instead of HTTP/2.
	 */
	public final static int HTTP_1_1_REQUIRED = 0xd;


	

	public static String read(int code) {
		
		/* trim tp byte */
		code &= 0xff;
		
		switch(code) {

		case NO_ERROR : return "NO_ERROR";
		case PROTOCOL_ERROR : return "PROTOCOL_ERROR";
		case INTERNAL_ERROR : return "INTERNAL_ERROR";
		case FLOW_CONTROL_ERROR : return "FLOW_CONTROL_ERROR";
		case SETTINGS_TIMEOUT : return "SETTINGS_TIMEOUT";
		case STREAM_CLOSED : return "STREAM_CLOSED";
		case FRAME_SIZE_ERROR : return "FRAME_SIZE_ERROR";
		case REFUSED_STREAM : return "REFUSED_STREAM";
		case CANCEL: return "CANCEL";
		case COMPRESSION_ERROR : return "COMPRESSION_ERROR";
		case CONNECT_ERROR : return "CONNECT_ERROR";
		case ENHANCE_YOUR_CALM : return "ENHANCE_YOUR_CALM";
		case INADEQUATE_SECURITY : return "INADEQUATE_SECURITY";
		case HTTP_1_1_REQUIRED : return "HTTP_1_1_REQUIRED";

		default: return "UNKNOWN_ERROR";

		}
	}
}
