package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed, not random: the Groovy compiler inlines these constants into the Spock
	// specs at compile time, so a per-JVM random value would never match at runtime.
	public static final UUID TXT_FILE_UUID = UUID.fromString("4f9f2b0a-3f0b-4f2e-9a1f-1e3c5b7d9a01");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("7c2b4d61-5a8e-4b33-8f6c-2d9e1a0b5c74");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
