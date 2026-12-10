package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed, not randomUUID(): the Groovy spec concatenates these into a static final String,
	// which the Groovy compiler folds into a literal at compile time. A random value would be
	// baked in from the compiler's JVM and never match the one generated at test runtime.
	public static final UUID TXT_FILE_UUID = UUID.fromString("4b5e1f4a-9c3d-4f2b-8a7e-1d6c5b4a3928");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("0f9c7d2e-5a1b-4e8c-9d3f-7b2a6c4e8d10");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
