package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed UUIDs prevent class-loading races when Spring Boot's context class
	// loader initialises FileExamples a second time (each randomUUID() call
	// would produce a different value, causing the FileStorageStub comparison
	// to fail).
	public static final UUID TXT_FILE_UUID = UUID.fromString("11111111-0000-0000-0000-000000000001");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("22222222-0000-0000-0000-000000000002");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
