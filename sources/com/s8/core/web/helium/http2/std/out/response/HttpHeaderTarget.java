package com.s8.core.web.helium.http2.std.out.response;


/**
 * The type of target header can be associated with.
 * 
 * @author pierreconvert
 *
 */
public enum HttpHeaderTarget {

	
	/**
	 * Request headers contain more information about the resource to be fetched, or
	 * about the client requesting the resource.
	 */
	REQUEST, 
	
	/**
	 * Response headers hold additional information about the response, like its
	 * location or about the server providing it.
	 */
	RESPONSE, 
	
	
	/**
	 * Entity headers contain information about the body of the resource, like its
	 * content length or MIME type.
	 */
	ENTITY, 
	
	
	/**
	 * General headers apply to both requests and responses, but with no relation to
	 * the data transmitted in the body.
	 */
	GENERAL;
}
