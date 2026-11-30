# Java 17 Migration Summary

## Status: BUILD SUCCESS — 12/12 tests pass

## Changes made

### 1. `pom.xml` — Spring Boot 1.2.3 → 2.7.18 (javax line, Java 17 compatible)
- Upgraded Spring Boot parent from `1.2.3.RELEASE` to `2.7.18` (last javax line before jakarta migration).
  Spring Framework is now at 5.3.39, fully Java 17 compatible.
- Removed all explicit `org.springframework:spring-*` dependency declarations (now managed by the BOM).
- Removed duplicate `spring-test` declaration.
- Removed `cglib-nodep` (cglib is bundled inside spring-core in Spring 5.x).
- Removed the old `http://repo.spring.io/milestone/` repository (all artifacts are on Maven Central).
- Removed explicit `spring.version` property.
- Added **GMavenPlus 3.0.2** plugin (`compileTests` goal) so the Groovy test source in
  `src/test/groovy` is compiled — without this, the Spock spec was silently skipped on every run.
- Upgraded Spock: `spock-core` and `spock-spring` from `1.0-groovy-2.4` to `2.3-groovy-3.0`.
  Groovy 2.4 is not Java 17 compatible; Groovy 3.0 (managed by Spring Boot BOM at 3.0.21) is.
- Replaced `groovy-all:2.4.3` with `org.codehaus.groovy:groovy:3.0.21` (version managed by Spring Boot BOM).
- Configured `maven-surefire-plugin` to include `**/*Spec*` patterns so Spock specs are discovered.

### 2. `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`
- Spring 5.0 changed `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])` to
  `generateETagHeaderValue(InputStream, boolean)`. Updated the override to the new signature.
  The new implementation reads the stream with `readAllBytes()` (Java 9+), hashes with SHA-512,
  and returns the weak-ETag prefix when `isWeak` is true.

### 3. `src/main/java/com/nurkiewicz/download/MainApplication.java`
- Added a `Converter<String, Date>` bean (anonymous class, not lambda, to preserve generic types
  for Spring's type introspection). This converter parses RFC 1123 HTTP date strings
  (e.g. `Mon, 30 Nov 2026 14:00:00 GMT`) into `java.util.Date`.
  Spring Boot auto-registers `Converter` beans in the `FormattingConversionService`, which
  enables `@RequestHeader("If-Modified-Since") Optional<Date>` in `DownloadController` to
  bind correctly. Without this, the Spring conversion service has no built-in
  `String → Date` converter for the HTTP date format.

### 4. `src/test/java/com/nurkiewicz/download/FileExamples.java`
- Changed `TXT_FILE_UUID` and `NOT_FOUND_UUID` from `UUID.randomUUID()` to fixed constants.
  With Spring Boot 2.7.x + `@ContextConfiguration(classes=[MainApplication])`, the Spring
  application context uses a different class loader than the Groovy/Spock test runner.
  `FileExamples` was therefore initialised twice, each time calling `UUID.randomUUID()` and
  producing a different value. The stub compared against the Spring-loaded value while the
  Groovy test built URLs from the Spock-loaded value, so every file lookup returned 404.
  Fixed UUIDs are identical regardless of which class loader initialises the class.

## Verification
```
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Next steps
- Consider migrating `@ContextConfiguration(classes=[MainApplication])` to `@SpringBootTest`
  in `DownloadControllerSpec` — this is the idiomatic Spring Boot 2.x/3.x test annotation and
  avoids the dual-class-loader issue entirely. This is a test-code change and should be done
  in a separate cycle after review.
- Guava 18.0 (2014) is very old but compiles and runs correctly on Java 17 for the APIs used
  (`Files.hash`, `Hashing.sha512`, `RateLimiter`, `MediaType`). Consider upgrading to Guava 32+
  in a future cycle to get Java 17 idiomatic replacements and security patches.
- `commons-io:2.4` is similarly old; upgrading to 2.17+ is low-risk and recommended.
