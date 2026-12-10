package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed, not UUID.randomUUID(): the Groovy compiler constant-folds these static finals into
	// the spec's request URLs at compile time, so a random value would bake the compiler's UUID
	// into the URL and never match the one the stub compares against at run time.
	public static final UUID TXT_FILE_UUID = UUID.fromString("00000000-0000-0000-0000-000000000001");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("00000000-0000-0000-0000-0000000000ff");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
