package com.s8.core.web.helium.http2.v2.streams;

import com.s8.core.web.helium.http2.v2.Http2ConnectionV2;

/**
 * Bucket of the internal map
 * @author pc
 *
 */
class Bucket {
	
	public final Http2ConnectionV2 connection;
	
	private Http2Stream head;
	
	public Bucket(Http2ConnectionV2 connection) {
		super();
		this.connection = connection;
	}
	
	public Http2Stream get(int identifier) {
		if(head!=null) {
			
			// start with head
			Http2Stream stream = head;
			
			/*
			 * remove all closed streams at the beginning
			 * of the list
			 */
			boolean isMostRecentReached = false;
			while(!isMostRecentReached) {
				if(stream.getIdentifier()==identifier) {
					return stream;
				}
				else if(stream.isClosed()) { // remove if closed
					if(stream.previous==null) { // is head
						head = stream.next;
					}
					else {
						stream.previous.next = stream.next;
					}
					if(stream.next!=null) {
						stream.next.previous = stream.previous;
					}
				}
				
				if(stream.next!=null) {
					stream = stream.next;
				}
				else {
					isMostRecentReached = true;
				}
			}
			
			// not found, so create it:

			// check if violating ever increasing rule for stream ID
			/*
			if(identifier<=highestIdentifier) {
				return null;
			}
			*/
			
			int initialWindowSize = connection.inbound.settings.getInitialWindowSize();
			Http2Stream newStream = new Http2Stream(connection, identifier, initialWindowSize);
			stream.next = newStream;
			newStream.previous = stream;
			return newStream;
			
		}
		else {

			// check if violating ever increasing rule for stream ID
			/*
			if(identifier<=highestIdentifier) {
				return null;
			}
			*/
			int initialWindowSize = connection.inbound.settings.getInitialWindowSize();
			return (head = new Http2Stream(connection, identifier, initialWindowSize));
		}
	}
}

