# Java 17 Upgrade Summary

## Status
✅ Build passes — 12/12 tests pass, 0 failures, 0 errors

---

## Changes Made

### 1. `pom.xml` — Spring Boot upgrade and dependency modernisation

**Spring Boot parent**: `1.2.3.RELEASE` → `2.7.18`
- Spring Boot 1.2.3 uses Spring Framework 4.1.x with CGLIB/ASM that cannot proxy Java 17 (v61) bytecode. Spring Boot 2.7.18 is the last javax line, fully compatible with Java 17, and brings Spring Framework 5.3.39 which supports Java 17 natively.
- Removed explicit `<spring.version>4.1.1.RELEASE</spring.version>` property (irrelevant with 2.7.x BOM).
- Removed all explicit Spring Framework dependency entries (`spring-beans`, `spring-context`, `spring-context-support`, `spring-webmvc`, `spring-web`, `spring-aop`, `spring-core`, `spring-expression`, duplicate `spring-test`) — now fully managed by the Boot 2.7.18 BOM at Spring Framework 5.3.39.
- Removed `cglib-nodep:3.1` — Spring Boot 2.7 bundles its own CGLIB; the old artifact conflicts.
- Removed Spring Milestone repository (`http://repo.spring.io/milestone/`) — not needed for a GA release.

**Guava**: `18.0` → `32.1.3-jre` — compatible with Java 17 strong encapsulation.

**commons-io**: `2.4` → `2.15.1` — Java 17 compatible.

**Groovy**: `org.codehaus.groovy:groovy-all:2.4.3` → `org.apache.groovy:groovy:4.0.15` (test scope)
- Group ID changed from `org.codehaus.groovy` to `org.apache.groovy` in Groovy 4.
- Groovy 4.x is required for Java 17 test compilation with Spock 2.x.

**Spock**: `1.0-groovy-2.4` → `2.3-groovy-4.0` (both `spock-core` and `spock-spring`)
- Spock 2.x uses JUnit 5 Platform (compatible with Surefire 3.x auto-detection).

**GMavenPlus plugin** `3.0.2` added
- Required to compile `src/test/groovy` sources — the original build had no Groovy compiler plugin, so the Spock test was never compiled or executed.

**maven-surefire-plugin** `2.17` → `3.5.2`
- Surefire 3.x auto-detects the JUnit Platform provider; needed for Spock 2.x.
- Added `*Spec.class` to `<includes>` so Surefire picks up Spock `Specification` subclasses.

### 2. `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`

Spring Framework 5.x removed `generateETagHeaderValue(byte[] bytes)` from `ShallowEtagHeaderFilter` and replaced it with `generateETagHeaderValue(InputStream inputStream, boolean isWeak)`. Updated the `@Override` to match the new signature using `InputStream.readAllBytes()`.

### 3. `src/test/java/com/nurkiewicz/download/FileExamples.java`

`TXT_FILE_UUID` and `NOT_FOUND_UUID` changed from `UUID.randomUUID()` to fixed constants (`UUID.fromString("11111111-...")` and `UUID.fromString("22222222-...")`).

**Root cause**: Spring Boot 2.7.18's test context bootstrapper (`SpringBootContextLoader`) loads the application context using a different classloader than the Groovy/Spock test runner. Because `UUID.randomUUID()` is called once per classloader instance, `FileExamples` was initialised twice with two different UUID values — the test URL used UUID_A, while `FileStorageStub`'s static import of `TXT_FILE_UUID` resolved to UUID_B. The lookup never matched, producing 404 for all positive tests. Using fixed UUID constants makes the lookup deterministic regardless of classloader order.

---

## Verification

```
mvn clean test

[INFO] Compiling 8 source files with javac [debug parameters release 17] to target/classes
[INFO] Compiling 3 source files with javac [debug parameters release 17] to target/test-classes
[INFO] Using Groovy 4.0.15 to perform compileTests.
[INFO] Compiled 1 file.
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## Next Steps

- **Content-Type charset**: Spring MVC 5.3 may append `; charset=UTF-8` to `text/plain` responses in some configurations. The `should return content type in response` test expects exactly `text/plain` — it passes today because the content type is derived from the `FilePointer.getMediaType()` Guava `MediaType` which carries no charset for plain `text/plain` probe results. If the OS `Files.probeContentType()` returns `text/plain; charset=UTF-8` on some systems, this test would fail. This is a pre-existing condition, not introduced by the upgrade.
- **Spring Boot 3 / Jakarta migration**: This upgrade stays on the javax namespace (Spring Boot 2.7.18, Spring Framework 5.3.39). A future migration to Spring Boot 3.x would require javax→jakarta namespace migration.
- **Guava deprecated API**: `com.google.common.io.Files.hash()` is deprecated in Guava 32.x; the alternative is `Files.asByteSource(file).hash(hashFunction)` in `FileSystemPointer`. The deprecation is advisory and does not affect correctness.
