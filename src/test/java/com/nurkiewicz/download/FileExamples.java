package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed UUIDs are required because Groovy 4.x evaluates static final String
	// initializers at compile time (the value is inlined as a ConstantValue attribute
	// in the class file). Using UUID.randomUUID() would produce different values at
	// compile time vs. test runtime, causing the stub lookup to always return empty.
	public static final UUID TXT_FILE_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("99999999-9999-9999-9999-999999999999");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
