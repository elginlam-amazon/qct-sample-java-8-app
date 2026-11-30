package com.nurkiewicz.download;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.convert.converter.Converter;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

@SpringBootApplication
class MainApplication {

	public static void main(String[] args) {
		SpringApplication.run(MainApplication.class, args);
	}

	/**
	 * Converts an RFC 1123 HTTP date string (e.g. "Mon, 30 Nov 2026 14:00:00 GMT")
	 * to a {@link Date}, enabling Spring to bind
	 * {@code @RequestHeader("If-Modified-Since") Optional<Date>} in controllers.
	 *
	 * Spring Boot auto-detects {@code Converter} beans and registers them in the
	 * application's {@code FormattingConversionService}. An anonymous class is used
	 * (not a lambda) so that Spring can introspect the generic type parameters at
	 * runtime via {@code Class.getGenericInterfaces()}.
	 */
	@Bean
	public Converter<String, Date> httpDateStringConverter() {
		return new Converter<String, Date>() {
			@Override
			public Date convert(String source) {
				try {
					ZonedDateTime zdt = ZonedDateTime.parse(source, DateTimeFormatter.RFC_1123_DATE_TIME);
					return Date.from(zdt.toInstant());
				} catch (DateTimeParseException e) {
					return null;
				}
			}
		};
	}
}
