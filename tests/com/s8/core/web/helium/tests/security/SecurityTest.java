package com.s8.core.web.helium.tests.security;

import java.io.IOException;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

import com.s8.core.web.helium.HeWebConfiguration;


/**
 * <p>
 * Base of the security tests: one class for each type of vulnerability, one
 * scenario for each way to exploit it. Hostile peers are played against local
 * servers (loopback only). A scenario passes if the attack is cut short AND if the
 * server still answers a normal client afterwards.
 * </p>
 * <p>
 * Run from the root of the project (keystores are in {@code config}), with
 * {@code -Xmx1g}. Arguments: names of the scenarios to play (default: all). Exit
 * code 0 on PASS, 1 on FAIL. {@link AllSecurityTests} runs all the classes.
 * </p>
 */
abstract class SecurityTest {


	interface Scenario { void play() throws Exception; }


	private final List<String> names = new ArrayList<>();

	private final List<Scenario> scenarios = new ArrayList<>();


	protected void add(String name, Scenario scenario) {
		names.add(name);
		scenarios.add(scenario);
	}


	/**
	 * @param selection names of the scenarios to play, all if empty
	 * @return the names of the scenarios which have failed
	 */
	List<String> play(List<String> selection) {
		List<String> failures = new ArrayList<>();
		for(int i = 0; i < names.size(); i++) {
			String name = names.get(i);
			if(selection.isEmpty() || selection.contains(name)) {
				String outcome = "pass";
				try { scenarios.get(i).play(); }
				catch(Exception | AssertionError e) {
					failures.add(name);
					outcome = "FAIL: " + (e instanceof AssertionError ? e.getMessage() : e.toString());
				}
				System.out.println("[" + getClass().getSimpleName() + "] " + name + " -> " + outcome);
			}
		}
		return failures;
	}


	/** Play, then exit (the threads of the servers would keep the JVM alive) */
	void run(String[] args) {
		List<String> selection = Arrays.asList(args);
		if(!names.containsAll(selection)) {
			System.out.println("Unknown scenario in " + selection + ", available: " + names);
			System.exit(2);
		}
		List<String> failures = play(selection);
		System.out.println("[" + getClass().getSimpleName() + "] " + (failures.isEmpty() ? "PASS" : "FAIL " + failures));
		System.exit(failures.isEmpty() ? 0 : 1);
	}


	/* <utilities> */

	static void check(boolean condition, String message) {
		if(!condition) { throw new AssertionError(message); }
	}


	static int findFreePort() throws IOException {
		try(ServerSocket socket = new ServerSocket(0)) { return socket.getLocalPort(); }
	}


	/** short delays and small limits, so that tests are quick */
	static void setLimits(HeWebConfiguration config) {
		config.http2Layer.requestTimeout = 1500;
		config.http2Layer.maxRequestBodySize = 4 * 1024 * 1024;
		config.rxLayer.maxConnections = 50;
	}


	static long usedMemoryMB() {
		for(int i = 0; i < 3; i++) { System.gc(); }
		long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
		for(BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) { used += pool.getMemoryUsed(); }
		return used >> 20;
	}


	/** Write until the server closes, or maxCount times. Returns the number of writes done. */
	static int flood(RawPeer peer, int maxCount, IntFunction<byte[]> chunks) {
		for(int i = 0; i < maxCount; i++) {
			if(flood(peer, 1, chunks.apply(i)) == 0) { return i; }
		}
		return maxCount;
	}


	/** Same, with the same bytes each time */
	static int flood(RawPeer peer, int maxCount, byte[] chunk) {
		for(int i = 0; i < maxCount; i++) {
			try { peer.write(chunk); }
			catch(IOException e) {
				peer.lastFailure = e;
				return i;
			}
		}
		return maxCount;
	}

	/* </utilities> */
}
