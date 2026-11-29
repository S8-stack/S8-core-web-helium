package com.s8.core.web.helium.tests.http2.router;

import com.s8.core.arch.silicon.SiliconConfiguration;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.web.helium.HeWebConfiguration;
import com.s8.core.web.helium.http2.HTTP2_Client;
import com.s8.core.web.helium.http2.router.Http2Router;
import com.s8.core.web.helium.rx.std.StdRxClient;
import com.s8.core.web.helium.rx.std.StdRxServer;


/**
 * <h1>RouterRoundTrip</h1>
 * <p>
 * End-to-end scenario, all links un-encrypted: source client → router →
 * target server. Several source connections, concurrent GET/POST/large
 * requests on each; verifies every response and that the router opened exactly
 * one back connection per front connection. Exit code 0 on PASS, 1 on FAIL.
 * </p>
 */
public class RouterRoundTrip {

	public static void main(String[] args) throws Exception {
		int targetPort = 1451, routerPort = 1452;
		/* args: [-v] [nConnections] [nRounds] */
		boolean isVerbose = args.length > 0 && args[0].equals("-v");
		int argOffset = isVerbose ? 1 : 0;
		int nConnections = args.length > argOffset ? Integer.parseInt(args[argOffset]) : 4;
		int nRounds = args.length > argOffset + 1 ? Integer.parseInt(args[argOffset + 1]) : 5;

		SiliconEngine ng = new SiliconEngine(SiliconConfiguration.createDefault4Cores());
		ng.start();

		/* target */
		TargetEchoServer target = new TargetEchoServer(ng, targetPort, isVerbose);
		target.start();

		/* router: Rx front, Rx back (no encryption) */
		HeWebConfiguration frontConfig = new HeWebConfiguration();
		frontConfig.name = "router-front";
		frontConfig.port = routerPort;
		frontConfig.http2Layer.isHTTP2Verbose = isVerbose;
		StdRxServer frontTransport = new StdRxServer(ng, frontConfig);

		HeWebConfiguration backConfig = new HeWebConfiguration();
		backConfig.name = "router-back";
		backConfig.http2Layer.isHTTP2Verbose = isVerbose;
		StdRxClient backRx = new StdRxClient(ng, backConfig, false);
		HTTP2_Client backClient = new HTTP2_Client(backRx, backConfig);

		Http2Router router = new Http2Router(frontTransport, frontConfig, backClient, "localhost", targetPort);
		router.start();

		/* source */
		HeWebConfiguration sourceConfig = new HeWebConfiguration();
		sourceConfig.name = "source";
		sourceConfig.http2Layer.isHTTP2Verbose = isVerbose;
		StdRxClient sourceRx = new StdRxClient(ng, sourceConfig, false);
		HTTP2_Client sourceClient = new HTTP2_Client(sourceRx, sourceConfig);
		sourceClient.start();

		SourceClientDriver driver = new SourceClientDriver(sourceClient, "localhost", routerPort);
		boolean isOk = driver.run(nConnections, nRounds, 30);

		int expectedRequests = nConnections * nRounds * 3;
		System.out.println("[RouterRoundTrip] front connections = " + router.getFrontConnectionCount()
		+ ", back connections = " + router.getBackConnectionCount()
		+ ", target connections = " + target.connectionCount.get() + " (expected " + nConnections + ")");
		System.out.println("[RouterRoundTrip] forwarded = " + router.getForwardedRequestCount()
		+ ", relayed = " + router.getRelayedResponseCount() + ", 502s = " + router.getGatewayErrorCount()
		+ ", target requests = " + target.requestCount.get() + " (expected " + expectedRequests + ")");

		isOk &= router.getFrontConnectionCount() == nConnections;
		isOk &= router.getBackConnectionCount() == nConnections;
		isOk &= target.connectionCount.get() == nConnections;
		isOk &= router.getForwardedRequestCount() == expectedRequests;
		isOk &= router.getRelayedResponseCount() == expectedRequests;
		isOk &= router.getGatewayErrorCount() == 0;
		isOk &= backRx.getConnectionCount() == nConnections;

		/*
		 * closing phase: closing every source connection must interrupt every
		 * front connection, which closes its mirroring back connection, which the
		 * target sees as an interruption
		 */
		driver.closeAll();
		long deadline = System.currentTimeMillis() + 5000;
		while(System.currentTimeMillis() < deadline && (router.getFrontInterruptedCount() < nConnections
				|| router.getBackClosedCount() < nConnections || target.interruptedCount.get() < nConnections)) {
			Thread.sleep(50);
		}
		System.out.println("[RouterRoundTrip] after closing sources: front interrupted = " + router.getFrontInterruptedCount()
		+ ", back closed = " + router.getBackClosedCount()
		+ ", target interrupted = " + target.interruptedCount.get() + " (expected " + nConnections + ")");
		isOk &= router.getFrontInterruptedCount() == nConnections;
		isOk &= router.getBackClosedCount() == nConnections;
		isOk &= target.interruptedCount.get() == nConnections;

		System.out.println(isOk ? "[RouterRoundTrip] PASS" : "[RouterRoundTrip] FAIL " + driver.getErrors());
		System.exit(isOk ? 0 : 1);
	}
}
