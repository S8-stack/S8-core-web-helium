package com.s8.core.web.helium.rx.std;

import com.s8.core.arch.silicon.watch.WatchSiTask;


/**
 * 
 * @author pierreconvert
 *
 */
public class SelectKeysTask implements WatchSiTask {


	/**
	 * 
	 */
	private final StdRxServer server;
	
	public SelectKeysTask(StdRxServer server) {
		this.server = server;
	}
	
	@Override
	public WatchSiTask run() {

		server.serve();

		
		/*
		 * WHATEVER happened - if running, we push a new SelectKeys task to re-iterate
		 */
		if(server.isRunning.get()) {
			return new SelectKeysTask(server);	
		}
		else {
			
			/* close server */
			server.close();
			
			/* no more keys watching */
			return null;
		}
	}

	

	@Override
	public String describe() {
		return "(Rx) SELECT_KEYS";
	}
}
