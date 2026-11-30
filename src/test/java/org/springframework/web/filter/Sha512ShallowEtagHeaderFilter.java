package org.springframework.web.filter;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;

import java.io.IOException;
import java.io.InputStream;

/**
 * Customises the shallow ETag filter to use SHA-512 instead of MD5/SHA-1,
 * matching the ETag generation in {@link com.nurkiewicz.download.FileSystemPointer}.
 *
 * Updated for Spring 5.x: overrides the InputStream-based variant of
 * generateETagHeaderValue instead of the removed byte[]-based variant.
 */
public class Sha512ShallowEtagHeaderFilter extends ShallowEtagHeaderFilter {

	@Override
	protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException {
		byte[] bytes = inputStream.readAllBytes();
		final HashCode hash = Hashing.sha512().hashBytes(bytes);
		String eTag = "\"" + hash + "\"";
		return isWeak ? "W/" + eTag : eTag;
	}
}
