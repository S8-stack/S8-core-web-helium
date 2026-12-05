package com.s8.core.web.helium.utilities;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.INFO;

public class QxConsole {
	
	
	public static final String ANSI_BLACK = "\u001B[30m";
	public static final String ANSI_RED = "\u001B[31m";
	public static final String ANSI_GREEN = "\u001B[32m";
	public static final String ANSI_YELLOW = "\u001B[33m";
	public static final String ANSI_BLUE = "\u001B[34m";
	public static final String ANSI_PURPLE = "\u001B[35m";
	public static final String ANSI_CYAN = "\u001B[36m";
	public static final String ANSI_WHITE = "\u001B[37m";

	
	// then !!
	public static final String ANSI_RESET = "\u001B[0m";
	
	
	public static void main(String[] args) {
		System.out.println(ANSI_BLUE+" this text is blue "+ANSI_RESET);
		LOG.record(INFO, QxConsole.class, null, "QxConsole", ANSI_BLUE+" this text is blue "+ANSI_RESET);
		
	}
}
