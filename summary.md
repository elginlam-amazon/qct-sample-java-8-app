# Java 17 Upgrade Summary

## Status: COMPLETE — Build passes, 12/12 tests green

---

## What was done

### Root problems found and fixed

1. **Spring Boot 1.2.3 → 2.7.18**  
   Spring Boot 1.x bundles an old ASM/CGLIB that cannot verify Java 17 (class file v61) bytecode. The compile passed but CGLIB proxy creation at runtime would have failed with `VerifyError` / "Unsupported class file major version". Upgraded to Spring Boot 2.7.18, the last javax (non-jakarta) Boot release with full Java 17 support (Spring Framework 5.3 internally).

2. **Groovy tests not compiling — Spock 1.0-groovy-2.4 / Groovy 2.4.3 silently skipped**  
   There was no Groovy compilation plugin in the POM. The 12 Spock tests in `src/test/groovy` were never compiled and never ran. Added `gmavenplus-plugin 3.0.2` with `addTestSources` + `compileTests` goals. Upgraded Spock to `2.3-groovy-4.0` and Groovy to `4.0.21` (required for Java 17 and Spock 2.x).

3. **Surefire 2.17 → 3.5.2**  
   Old surefire only scanned `**/*Test.java` patterns. Updated to 3.5.2 (JUnit Platform provider, auto-discovered by Spock 2.x's SpockEngine). Added `**/*Spec.class` to includes so `DownloadControllerSpec` is picked up.

4. **Duplicate `spring-test` dependency removed**  
   The POM had two declarations of `org.springframework:spring-test`, causing a Maven warning. Removed all explicit Spring Framework artifact declarations (now managed by Spring Boot 2.7 BOM).

5. **`cglib-nodep 3.1` removed**  
   Spring Framework 5.3 (via Boot 2.7) bundles a repackaged cglib. Standalone `cglib-nodep` is not needed and conflicts with Spring's internal one.

6. **`Sha512ShallowEtagHeaderFilter.generateETagHeaderValue` signature update**  
   Spring changed `protected String generateETagHeaderValue(byte[] bytes)` to `protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException` in Spring 4.2. Updated the override in `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` to use `ByteStreams.toByteArray(inputStream)` to read bytes from the stream.

7. **`FileExamples` UUID constants fixed**  
   Spring Boot 2.7's `SpringBootContextLoader` triggers `SpringApplication.run()`, creating the application context through a different classloader path than the Spock test runner. Because `UUID.randomUUID()` produces different values in each classloader namespace, `FileStorageStub`'s `TXT_FILE_UUID` did not match what `DownloadControllerSpec` used to construct the URL — causing all 11 `TXT_FILE_UUID`-based tests to return 404. Changed both `TXT_FILE_UUID` and `NOT_FOUND_UUID` to `UUID.fromString(...)` fixed constants. `UUID.equals()` is value-based, so fixed UUID strings produce equal values across classloader boundaries.

8. **Guava 18.0 → 33.3.1-jre**  
   Guava 18.0 (2015) is incompatible with Java 17 module-path restrictions and JPMS conventions. Updated to the `-jre` variant for Java 8+ platform compatibility.

9. **commons-io 2.4 → 2.17.0**  
   Updated to current stable release. API used (`FileUtils.ONE_MB`) is unchanged.

10. **Removed old Spring milestone repository**  
    All Spring Boot 2.7 / Spring 5.3 artifacts are in Maven Central.

---

## Dependency changes summary

| Dependency | Before | After |
|---|---|---|
| `spring-boot-starter-parent` | 1.2.3.RELEASE | 2.7.18 |
| `spock-core` | 1.0-groovy-2.4 | 2.3-groovy-4.0 |
| `spock-spring` | 1.0-groovy-2.4 | 2.3-groovy-4.0 |
| `groovy-all` (codehaus) | 2.4.3 | removed |
| `org.apache.groovy:groovy` | — | 4.0.21 (new) |
| `gmavenplus-plugin` | — | 3.0.2 (new) |
| `maven-surefire-plugin` | 2.17 | 3.5.2 |
| `maven-compiler-plugin` | 3.16.0 | 3.13.0 (kept at compatible) |
| `guava` | 18.0 | 33.3.1-jre |
| `commons-io` | 2.4 | 2.17.0 |
| `cglib-nodep` | 3.1 | removed |
| All explicit `org.springframework:spring-*` | 4.1.6.RELEASE (each) | removed (managed by Boot BOM) |

---

## Test results

```
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

All 12 Spock specifications in `DownloadControllerSpec` pass, including:
- GET/HEAD download serving with 200 OK
- 404 for missing files
- ETag caching (304 Not Modified)
- If-Modified-Since caching
- Content-Length and Content-Type headers

---

## Next steps

None — build is fully green on Java 17.
