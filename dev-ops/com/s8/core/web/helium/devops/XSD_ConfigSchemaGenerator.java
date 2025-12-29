package com.s8.core.web.helium.devops;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;

import com.s8.base.io.xml.codebase.XML_Codebase;
import com.s8.base.io.xml.handler.type.XML_TypeCompilationException;
import com.s8.core.web.helium.HeWebConfiguration;

public class XSD_ConfigSchemaGenerator {


	public static void main(String[] args) throws XML_TypeCompilationException, IOException {

		XML_Codebase lexicon = XML_Codebase.from(HeWebConfiguration.class);
		Writer writer = new FileWriter(new File("config/schema.xsd"));
		lexicon.xsd_writeSchema(writer);
		writer.close();
	}


}
