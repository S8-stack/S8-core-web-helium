package com.s8.core.web.helium.tests.security;

import java.util.ArrayList;
import java.util.List;


/**
 * Runs all the security tests in the same JVM. See {@link SecurityTest}.
 */
public class AllSecurityTests {

	public static void main(String[] args) {
		SecurityTest[] tests = {
				new ServerCrashTest(),
				new HpackBombTest(),
				new HeaderFloodTest(),
				new StreamExhaustionTest(),
				new RapidResetTest(),
				new ControlFrameFloodTest(),
				new BodyMemoryTest(),
				new ConnectionExhaustionTest(),
				new S3lUnauthenticatedTest(),
				new LegitimateTrafficTest()
		};
		List<String> failures = new ArrayList<>();
		for(SecurityTest test : tests) { failures.addAll(test.play(List.of(args))); }
		System.out.println("[AllSecurityTests] " + (failures.isEmpty() ? "PASS" : "FAIL " + failures));
		System.exit(failures.isEmpty() ? 0 : 1);
	}
}
