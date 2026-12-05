package com.s8.core.web.helium.utilities;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

import com.s8.base.io.xml.codebase.XML_Codebase;
import com.s8.core.web.helium.HeWebConfiguration;

import static com.s8.api.S8.LOG;
import static com.s8.api.log.S8LogEntryNature.INFO;

public class XSD_Generator {

	public static void main(String[] args) throws Exception {
		
		XML_Codebase context = XML_Codebase.from(HeWebConfiguration.class);
		
		Writer writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(new File("config/schema.xsd"))));
		context.xsd_writeSchema(writer);
		writer.close();
		
		System.out.println("XSD schema generated");
		LOG.record(INFO, XSD_Generator.class, null, "XSD_Generator", "XSD schema generated");
	}
	
	
}
