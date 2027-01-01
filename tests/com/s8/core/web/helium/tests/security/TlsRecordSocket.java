package com.s8.core.web.helium.tests.security;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;


/**
 * Transport of a TLS client, which measures the application data records received.
 */
class TlsRecordSocket extends Socket {

	private final static int HEADER_LENGTH = 5, APPLICATION_DATA = 23;

	private final byte[] header = new byte[HEADER_LENGTH];

	private int headerLength = 0;

	/** bytes left in the current record */
	private int left = 0;

	private volatile int largestRecord = 0;


	TlsRecordSocket(int port) throws IOException {
		super("127.0.0.1", port);
	}


	/** @return the size of the largest record, header included */
	int getLargestRecord() {
		return largestRecord;
	}


	@Override
	public InputStream getInputStream() throws IOException {
		return new FilterInputStream(super.getInputStream()) {

			@Override
			public int read() throws IOException {
				byte[] b = new byte[1];
				return read(b, 0, 1) < 0 ? -1 : b[0] & 0xff;
			}

			@Override
			public int read(byte[] bytes, int offset, int length) throws IOException {
				int n = super.read(bytes, offset, length);
				for(int i = 0; i < n; i++) { onByte(bytes[offset + i]); }
				return n;
			}
		};
	}


	private void onByte(byte b) {
		if(left > 0) { left--; }
		else {
			header[headerLength++] = b;
			if(headerLength == HEADER_LENGTH) {
				headerLength = 0;
				left = ((header[3] & 0xff) << 8) | (header[4] & 0xff);
				if(header[0] == APPLICATION_DATA) { largestRecord = Math.max(largestRecord, HEADER_LENGTH + left); }
			}
		}
	}
}
