package com.s8.core.web.helium.http2.client;


/**
 * <h1>Http2ResponseHandler</h1>
 * <p>
 * Per-request callback of the HTTP/2 client. Exactly one of the two methods is
 * invoked, once, for each request sent through
 * {@link Http2ClientStream#send(Http2ClientRequest, Http2ResponseHandler)}.
 * </p>
 *
 * <h2>Threading</h2>
 * <p>
 * ENDPOINT OPERATED: callbacks run on the selector loop thread of the transport
 * client hosting the connection. They must return quickly and must not block;
 * long processing must be handed to another thread. It is however legal (and
 * common, e.g. in the router) to issue sends on <i>other</i> connections from
 * these callbacks, since sending is thread-safe.
 * </p>
 *
 * @author pc
 */
public interface Http2ResponseHandler {


	/**
	 * <p>
	 * The complete response (headers and, if any, body) has been received, i.e.
	 * the server sent its END_STREAM flag.
	 * </p>
	 *
	 * @param response the response
	 */
	public void onResponse(Http2ClientResponse response);


	/**
	 * <p>
	 * No complete response will ever be delivered for this request: the
	 * connection was closed or failed, the stream was reset by the server, or a
	 * protocol error occurred.
	 * </p>
	 *
	 * @param cause human-readable cause
	 */
	public void onAborted(String cause);

}
