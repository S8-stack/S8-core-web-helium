package com.s8.core.web.helium.rx.std;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import com.s8.core.web.helium.HeClient;
import com.s8.core.web.helium.HeEndpointHandler;
import com.s8.core.web.helium.HeException;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.rx.RxConfiguration;
import com.s8.core.web.helium.rx.RxConnectionConfiguration;
import com.s8.core.web.helium.rx.RxEndpoint;

public abstract class StdRxClient implements HeClient, RxEndpoint {


	
	private final String name;
	
	private StdRxConnection connection;
	
	private HeEndpointHandler handler;

	private Selector selector;
	
	public final String host;

	private int port;

	private RxConnectionConfiguration connectionConfig;

	private AtomicBoolean isRunning;

	public StdRxClient(HeWebConfiguration configuration) {
		super();
		
		// setup
		this.name = configuration.name;
		this.host = configuration.host;
		this.port = configuration.port;

		initialize(configuration.rxLayer);
	}

	@Override
	public String getName() {
		return name;
	}
	
	/**
	 * Make initial setup
	 * 
	 * @param props
	 */
	private void initialize(RxConfiguration props) {

		/* derive connection configuration */
		RxConnectionConfiguration config = new RxConnectionConfiguration();
		config.socketConfiguration = props.socketConfiguration;
		config.initialNetworkBufferCapacity = props.networkBufferInitialCapacity;
		config.isVerbose = props.isVerbose;
		connectionConfig = config;
	}

	
	@Override
	public void bindHandler(HeEndpointHandler handler) {
		this.handler = handler;
	}
	
	

	@Override
	public void start() throws IOException, Exception {

		startRxLayer();
	}

	public void startRxLayer() throws IOException, HeException {

		isRunning = new AtomicBoolean(false);

		SocketChannel socketChannel = SocketChannel.open();
		boolean isEstablished = socketChannel.connect(new InetSocketAddress(host, port));
		socketChannel.configureBlocking(false);

		selector = Selector.open();

		// no selection so far, but build key
		SelectionKey selectionKey = socketChannel.register(selector, 0);

		/* create connection */
		connection = new StdRxConnection(this, name, socketChannel, connectionConfig);
		connection.setSelectionKey(selectionKey);
		
		connection.bind(handler.createConnectionHandler(connection));
		connection.initialize();

		if (!isEstablished) {
			connection.connect();
		}

		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				StdRxClient.this.run();
			}
		});
		thread.start();

	}

	public void run() {
		isRunning.set(true);

		while (isRunning.get()) {
			System.out.println("\t->client loop started");
			try {

				/* <update> */

				connection.updateInterestOps();

				/* </update> */

				// use timeout here
				selector.select();

				Set<SelectionKey> keySet = selector.selectedKeys();
				Iterator<SelectionKey> keyIterator = keySet.iterator();

				if (keyIterator.hasNext()) {
					SelectionKey key = keyIterator.next();
					keyIterator.remove();

					if (key != null) {
						connection.processReadyOps();
					}
				}

				// Thread.sleep(250);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}

	@Override
	public void send() {
		connection.send();
	}
	
	@Override
	public void receive() {
		connection.receive();
	}

	public void connect() {
		connection.connect();
	}

	@Override
	public void keySelectorWakeup() {
		selector.wakeup();
	}
}
