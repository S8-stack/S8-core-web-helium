package com.s8.core.web.helium;

import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;

import com.s8.core.web.helium.rx.RxConnectionConfiguration;

public class HeConnectionArgs {

	/**
	 * Rx layer
	 */
	public RxConnectionConfiguration rxConfiguration;

	/**
	 * Rx layer
	 */
	public SelectionKey selectionChannel;

	
	/**
	 * Rx layer
	 */
	public SocketChannel socketChannel;

}
