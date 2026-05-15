package com.s8.core.web.helium.s3l.std.out;

import java.io.IOException;
import java.nio.ByteBuffer;

public abstract class FrameComposing implements Composing {

	@Override
	public int compose(StdS3lOutbound outbound, ByteBuffer networkBuffer) throws IOException {
		// TODO Auto-generated method stub
		return 0;
	}
	
	
	public abstract int composeHead();
	
	public abstract int composeBody(StdS3lOutbound outbound, ByteBuffer networkBuffer);
}
