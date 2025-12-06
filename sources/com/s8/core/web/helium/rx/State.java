package com.s8.core.web.helium.rx;

import com.s8.core.web.helium.rx.std.StdRxConnection;

/**
 * 
 * @author pierreconvert
 *
 */
abstract class State {


	StdRxConnection connection;
	
	public int ops;

	public State(StdRxConnection connection) {
		super();
		this.connection = connection;
	}


	/**
	 * (can operate the connection level)
	 */
	public abstract void updateObservables();

	
	/**
	 * 
	 */
	public abstract void operate();


}
