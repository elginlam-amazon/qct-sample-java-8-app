package com.nurkiewicz.download;

import java.io.File;
import java.net.URL;
import java.util.UUID;

public class FileExamples {

	// Fixed, not random: the Groovy 3+ compiler inlines static final fields into
	// constant expressions at compile time (ExpressionUtils.transformInlineConstants),
	// so a random value would be baked into DownloadControllerSpec's URLs and never
	// match the one FileStorageStub generates at runtime.
	public static final UUID TXT_FILE_UUID = UUID.fromString("0a9b35f8-7a1e-4f0c-9a0e-1f6c2d3b4e55");
	public static final FilePointer TXT_FILE = txtFile();
	public static final UUID NOT_FOUND_UUID = UUID.fromString("5c1d6e72-3b84-4a19-8f2d-7e0c9a1b2d46");

	private static FileSystemPointer txtFile() {
		final URL resource = FileStorageStub.class.getResource("/download.txt");
		final File file = new File(resource.getFile());
		return new FileSystemPointer(file);
	}


}
