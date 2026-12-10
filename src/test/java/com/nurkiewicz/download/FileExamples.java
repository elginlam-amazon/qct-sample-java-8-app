package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Must be fixed, not random: the Groovy compiler constant-folds these static final
	// fields into the Spock spec's string literals at build time, so a random value would
	// never match the one this class produces when it re-initializes at test runtime.
	public static final UUID TXT_FILE_UUID = UUID.fromString("00000000-0000-0000-0000-000000000001");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("00000000-0000-0000-0000-000000000002");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
