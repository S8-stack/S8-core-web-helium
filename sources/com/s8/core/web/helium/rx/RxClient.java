package com.s8.core.web.helium.rx;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import com.s8.core.web.helium.HeConnectionArgs;
import com.s8.core.web.helium.HeWebConfiguration;

public abstract class RxClient implements RxEndpoint {

	private RxConnection connection;

	private Selector selector;

	private String hostname;

	private int port;
	

	private RxConnectionConfiguration connectionConfig;

	private AtomicBoolean isRunning;


	public RxClient(HeWebConfiguration configuration) {
		super();
		initialize(configuration.rxLayer);
	}
	
	
	
	/**
	 * Make initial setup
	 * @param props
	 */
	private void initialize(RxProperties props) {
		// setup
		this.hostname = props.hostname;
		this.port = props.port;
		
		/* derive connection configuration */
		RxConnectionConfiguration config = new RxConnectionConfiguration();
		config.socketConfiguration = props.socketConfiguration;
		config.initialNetworkBufferCapacity = props.bufferInitialCapacity;
		config.isVerbose = props.isVerbose;
		connectionConfig = config;
	}



	/**
	 * 
	 * @param args
	 * @return
	 * @throws IOException
	 */
	public abstract RxConnectionHandler createConnectionHandler();
	
	

	@Override
	public void start() throws IOException, Exception {

		startRxLayer();
	}

	
	public void startRxLayer() throws IOException {

		isRunning = new AtomicBoolean(false);

		
		SocketChannel socketChannel = SocketChannel.open();
		boolean isEstablished = socketChannel.connect(new InetSocketAddress(hostname, port));
		socketChannel.configureBlocking(false);

		selector = Selector.open();

		// no selection so far, but build key
		SelectionKey selectionKey = socketChannel.register(selector, 0);

		/* create connection */
		HeConnectionArgs args = new HeConnectionArgs();
		args.rxConfiguration = connectionConfig;
		args.selectionChannel = selectionKey;
		args.socketChannel = socketChannel;
		
		
		connection = new RxConnection(this, hostname, args, createConnectionHandler());

		if(!isEstablished) {
			connection.connect();			
		}

		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				RxClient.this.run();
			}
		});
		thread.start();

	}

	public void run() {
		isRunning.set(true);

		while(isRunning.get()) {
			System.out.println("\t->client loop started");
			try {

				/* <update> */

				connection.updateInterestOps();

				/* </update> */

				// use timeout here
				selector.select();

				Set<SelectionKey> keySet = selector.selectedKeys();
				Iterator<SelectionKey> keyIterator = keySet.iterator();

				if(keyIterator.hasNext()) {
					SelectionKey key = keyIterator.next();
					keyIterator.remove();

					if(key!=null) {
						connection.processReadyOps();
					}
				}



				//Thread.sleep(250);
			}
			catch (Exception e) {
				e.printStackTrace();
			}	
		}
	}

	public void send() {
		connection.send();
	}

	public void connect() {
		connection.connect();
	}


	@Override
	public void keySelectorWakeup() {
		selector.wakeup();
	}
}
