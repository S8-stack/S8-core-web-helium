package com.s8.core.web.helium.rx;

import com.s8.core.web.helium.rx.std.StdRxConnection;

public class RxOpRequest {

	public static final int REGISTER = 1;
	public static final int CHANGEOPS = 2;

	public StdRxConnection connection;
	public int type;
	public int ops;

	public RxOpRequest(StdRxConnection connection, int type, int ops) {
		this.connection = connection;
		this.type = type;
		this.ops = ops;
	}
}
