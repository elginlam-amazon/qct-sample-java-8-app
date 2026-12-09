package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed UUIDs avoid cross-classloader mismatch: SpringBootContextLoader creates the
	// application context in a different classloader path than the Spock test runner.
	// UUID.equals() is value-based, so fixed constants are equal across classloaders.
	public static final UUID TXT_FILE_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("22222222-2222-2222-2222-222222222222");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
