package com.s8.core.web.helium.tests.http2.client;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Client;
import com.s8.core.web.helium.plain.PlainClient;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.tests.http2.router.SourceClientDriver;
import com.s8.core.web.helium.tests.http2.router.TargetEchoServer;


/**
 * <h1>Http2ClientRoundTrip</h1>
 * <p>
 * Proves the HTTP/2 client alone (no router): several plain connections to a
 * {@link TargetEchoServer}, concurrent GET/POST/large requests on each, all
 * responses verified. Exit code 0 on PASS, 1 on FAIL.
 * </p>
 */
public class Http2ClientRoundTrip {

	public static void main(String[] args) throws Exception {
		int port = 1441;
		/* args: [-v] [nConnections] [nRounds] */
		boolean isVerbose = args.length > 0 && args[0].equals("-v");
		int argOffset = isVerbose ? 1 : 0;
		int nConnections = args.length > argOffset ? Integer.parseInt(args[argOffset]) : 4;
		int nRounds = args.length > argOffset + 1 ? Integer.parseInt(args[argOffset + 1]) : 5;

		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();

		TargetEchoServer target = new TargetEchoServer(ng, port, isVerbose);
		target.start();

		HeWebConfiguration clientConfig = new HeWebConfiguration();
		clientConfig.name = "source";
		clientConfig.http2Layer.isHTTP2Verbose = isVerbose;
		StdRxClient rxClient = new StdRxClient(ng, clientConfig, false);
		HTTP2_Client client = new HTTP2_Client(new PlainClient(rxClient, isVerbose), clientConfig);
		client.start();

		SourceClientDriver driver = new SourceClientDriver(client, "localhost", port);
		boolean isOk = driver.run(nConnections, nRounds, 20);

		System.out.println("[Http2ClientRoundTrip] target connections = " + target.connectionCount.get()
		+ " (expected " + nConnections + "), requests = " + target.requestCount.get()
		+ " (expected " + (nConnections * nRounds * 3) + ")");

		isOk &= target.connectionCount.get() == nConnections;
		isOk &= rxClient.getConnectionCount() == nConnections;

		System.out.println(isOk ? "[Http2ClientRoundTrip] PASS" : "[Http2ClientRoundTrip] FAIL " + driver.getErrors());
		System.exit(isOk ? 0 : 1);
	}
}
