package org.springframework.web.filter;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.util.FileCopyUtils;

public class Sha512ShallowEtagHeaderFilter extends ShallowEtagHeaderFilter {

	@Override
	protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException {
		final HashCode hash = Hashing.sha512().hashBytes(FileCopyUtils.copyToByteArray(inputStream));
		return (isWeak ? "W/\"" : "\"") + hash + "\"";
	}
}
