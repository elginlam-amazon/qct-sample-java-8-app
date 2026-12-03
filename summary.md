# Java 17 Upgrade Summary — `download-server`

Target: **Java 17 on the javax namespace** (Spring Boot 2.7 / Spring Framework 5.3 track).
No `javax.*` → `jakarta.*` migration was performed, per the namespace guardrail.

Result: `mvn clean verify` succeeds — **zero compilation errors, 12 tests run, 0 failures**.
Compiled classes are class-file major version 61 (Java 17).

## What changed

### `pom.xml`

The OpenRewrite pass set `java.version=17` and the compiler `release`, but left the Spring stack on
Spring Boot 1.2.3 / Spring Framework 4.1.6, which cannot run on Java 17 (Spring 4's CGLIB/ASM does not
understand class-file v61). Per KB doc 25, Java 17 + javax maps to Spring Boot 2.7 / Spring 5.3, so the
version bump was completed manually:

- Parent `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18** (last 2.7 release; javax, Java 17-capable).
  Resolves Spring Framework **5.3.31** and embedded Tomcat **9.0.83** (Servlet 4, `javax.servlet`).
- Removed the nine hand-pinned `org.springframework:spring-*` 4.1.6.RELEASE dependencies and the explicit
  `1.2.3.RELEASE` versions on the Boot starters — all are now BOM-managed, which removes the previously
  mixed/stale version set. `spring-test` had been declared twice (Maven warned about the duplicate).
- Dropped `spring-context-support` (unused by this codebase) and `cglib:cglib-nodep:3.1` (CGLIB is
  repackaged inside `spring-core`; the standalone 3.1 jar predates Java 9 and is a JDK-overlap hazard).
- `commons-io` 2.4 → **2.16.1**; `com.google.guava` 18.0 → **32.1.3-jre** (also clears CVE-2023-2976).
- Test stack moved to Java 17-capable versions: `groovy-all:2.4.3` (a *compile*-scoped dependency) →
  BOM-managed `org.codehaus.groovy:groovy` **3.0.19** in test scope, and Spock
  `1.0-groovy-2.4` → **2.3-groovy-3.0** (`spock-core` + `spock-spring`). Groovy 2.4 cannot run on Java 17.
- Removed the `http://repo.spring.io/milestone/` repository. Maven 3.9 blocks plain-HTTP repositories
  (`maven-default-http-blocker`), which hard-failed the build; everything needed is on Maven Central.
- Dropped the explicit `maven-compiler-plugin` version (OpenRewrite had written `3.16.0`, which does not
  exist) so the parent-managed 3.10.1 is used, keeping `<release>${java.version}</release>`.
- The Spock specification in `src/test/groovy` was **never wired into the build** — no Groovy compiler
  plugin had ever been declared, so the suite was silently dead. Added `gmavenplus-plugin` (`compileTests`)
  and a Surefire `**/*Spec.java` include so `DownloadControllerSpec` actually compiles and runs.

### Source changes

- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` — the only
  compilation error. `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])` was replaced in
  Spring 4.3+ by `generateETagHeaderValue(InputStream, boolean isWeak)`. The override now uses the new
  signature and honours the weak-ETag flag; the SHA-512 hashing behaviour is unchanged.
- `src/test/java/com/nurkiewicz/download/FileExamples.java` — dropped `final` from the three fixture
  fields. The Groovy compiler inlines `static final` constants at compile time, so it baked one random
  `TXT_FILE_UUID` into the compiled spec while `FileStorageStub` generated a different one at runtime,
  making 11 of 12 tests return 404. No assertion was changed or weakened.
- `src/main/java/com/nurkiewicz/download/FileSystemPointer.java` — `Files.hash(file, hashFunction)` is
  deprecated in modern Guava; switched to `Files.asByteSource(file).hash(...)`. Same digest, verified by
  the ETag tests.
- `src/main/java/com/nurkiewicz/download/MainApplication.java` — kept OpenRewrite's
  `new Integer("1234")` → `Integer.valueOf("1234")`.

Verified still valid on Spring 5.3 (both are removed in Spring 6, so they pin this app to the javax line):
`HttpMethod` as a controller handler argument, and `@RequestHeader(...) Optional<Date>` header binding.

## Next steps (non-blocking)

1. **Spring Boot 2.7.18 is end-of-life (OSS support ended Nov 2023).** It is the correct landing spot for
   a javax + Java 17 target, but a follow-up iteration should decide whether to take the Boot 3.x hop.
   That hop requires the full `javax.*` → `jakarta.*` migration plus replacing two APIs this app relies on
   that were removed in Spring 6: the `HttpMethod` handler-method argument and `Optional<Date>`
   `@RequestHeader` binding (both in `DownloadController`). Keep it as a separate iteration.
2. **Transitive CVEs inherited from the 2.7.18 BOM**, none reachable from this code but worth a scan:
   `jackson-databind` 2.13.5, `snakeyaml` 1.30, `logback-classic` 1.2.12, `tomcat-embed-core` 9.0.83.
   They cannot be bumped far without leaving the javax line, so treat them as a Boot 3 driver rather than
   patching in place.
3. `commons-codec` is declared but unused by any source file — a candidate for removal.
4. `src/main/resources/logback.xml` nests an `<appender>` element directly inside `<root>` instead of
   using `<appender-ref>`. Logback tolerates it, but it is non-standard and should be cleaned up.
5. `FileSystemStorage` is still the stub described in its own Javadoc (it returns `logback.xml` for every
   UUID). That is pre-existing application behaviour, untouched by this upgrade.
6. No `spring-boot-maven-plugin` is declared, so `mvn package` produces a plain jar rather than an
   executable fat jar. This matches the pre-upgrade build and was left as-is.
