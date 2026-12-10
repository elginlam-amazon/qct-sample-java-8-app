package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed, not UUID.randomUUID(): the Groovy 3 compiler inlines static final constants by
	// reflectively reading them in the compiler JVM, so a random value would be baked into
	// DownloadControllerSpec's bytecode and never match the one generated at test runtime.
	public static final UUID TXT_FILE_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");
	public static final UUID NOT_FOUND_UUID = UUID.fromString("22222222-2222-2222-2222-222222222222");
	public static final FilePointer TXT_FILE = txtFile();

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
