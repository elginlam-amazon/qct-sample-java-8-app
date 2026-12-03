package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Not `final`: the Groovy compiler inlines static final constants at compile time, which would
	// bake a different random UUID into the Spock specs than the one the stub sees at runtime.
	public static UUID TXT_FILE_UUID = UUID.randomUUID();
	public static FilePointer TXT_FILE = txtFile();
	public static UUID NOT_FOUND_UUID = UUID.randomUUID();

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
