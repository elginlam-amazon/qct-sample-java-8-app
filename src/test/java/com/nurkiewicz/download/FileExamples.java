package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed, not UUID.randomUUID(): the Groovy compiler constant-folds the Spock spec's
	// `static final String TEXT_FILE` built from TXT_FILE_UUID, freezing whatever value this
	// field held in the build JVM into the class file. A random value would therefore never
	// match the one regenerated at test runtime.
	public static final UUID TXT_FILE_UUID = UUID.fromString("00000000-0000-0000-0000-00000000f11e");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("00000000-0000-0000-0000-000000404040");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
