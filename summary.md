# Java 17 upgrade – iteration 3 summary

`mvn clean verify` is green: zero compilation errors, 16/16 Spock specs passing, executable
Spring Boot jar built.

## Target

Java 17 on the **javax** line: Spring Boot **2.7.18** (Spring Framework 5.3.31, Spring Test 5.3.31).
No `javax.*` → `jakarta.*` migration — the whole stack stays on javax, as required for the 2.7 target.

## What changed in this iteration

The OpenRewrite pass only set `java.version=17`, bumped `maven-compiler-plugin`/`commons-codec`
and replaced `new Integer("1234")` with `Integer.valueOf`; the POM was otherwise still on
Spring Boot 1.2.3 with Spring 4.1.6 pinned by hand, so the build could not even resolve. The
remaining work was finished manually.

### `pom.xml`

- Parent `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18**; starters (`web`, `actuator`,
  `test`) are now versionless and inherit the parent BOM.
- Removed all hand-pinned `org.springframework:spring-*` 4.1.6 dependencies (core, beans,
  context, context-support, web, webmvc, aop, expression, test) and the unused
  `spring.version=4.1.1.RELEASE` property. They are supplied transitively by the starters;
  leaving them pinned produced a mixed 4.x/5.x classpath. Effective Spring Framework version is
  now 5.3.31 everywhere (verified with `dependency:tree`).
- Removed the duplicate `spring-test` declaration (Maven warning) and the
  `spring-test` exclusion from `spring-boot-starter-test`.
- Removed `cglib:cglib-nodep:3.1` — Spring has bundled repackaged CGLIB since 3.2 and modern
  Spock mocks via byte-buddy, so the standalone artifact only creates conflicts.
- Removed the unreachable `http://repo.spring.io/milestone/` repository (plain HTTP is blocked
  by Maven 3.9 anyway, and nothing is resolved from it).
- Test stack migrated as one unit: `spock-core`/`spock-spring` **1.0-groovy-2.4 → 2.3-groovy-3.0`
  and monolithic compile-scoped `groovy-all:2.4.3` → test-scoped `org.codehaus.groovy:groovy`
  (3.0.19, managed by the parent). Groovy 2.4 cannot target Java 17 bytecode.
- Added `gmavenplus-plugin` (`compile`, `compileTests`) — Spock 1.x relied on old plugin
  defaults to compile `src/test/groovy`; without an explicit Groovy compiler the specs are
  silently skipped.
- Configured `maven-surefire-plugin` includes to add `**/*Spec.java` so the JUnit-Platform-based
  Spock specs are actually discovered (Spock 2 has no JUnit 4 runner).
- Added `spring-boot-maven-plugin` (version and `repackage` execution inherited from the parent)
  so `target/download-server-0.0.1-SNAPSHOT.jar` is an executable Boot jar — without it the
  `ENABLE_RUNTIME_VALIDATION=true` smoke-start check has nothing to launch. Verified from the
  manifest: `Main-Class: org.springframework.boot.loader.JarLauncher`,
  `Start-Class: com.nurkiewicz.download.MainApplication`, `Spring-Boot-Version: 2.7.18`,
  `Build-Jdk-Spec: 17`. The jar itself was not executed, per instructions.

### Source fixes

- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` —
  `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])` was removed in Spring 5; overrides
  the current `generateETagHeaderValue(InputStream, boolean isWeak)` and honours the weak-ETag
  flag. Same SHA-512 ETag value as before.
- `src/test/java/com/nurkiewicz/download/FileExamples.java` — `TXT_FILE_UUID` /
  `NOT_FOUND_UUID` are now fixed UUIDs instead of `UUID.randomUUID()`. The Groovy 3 compiler
  constant-folds `FileExamples.TXT_FILE_UUID` into the spec's `static final String TEXT_FILE`
  at **compile** time (`ExpressionUtils.transformInlineConstants` reflectively reads the field
  in the compiler JVM), so a per-JVM random value baked a build-time UUID into the bytecode that
  could never match the runtime one — every request 404'd and 11 of 12 specs failed. With fixed
  fixture UUIDs the compile-time and runtime values agree. Nothing the specs assert was changed.

`MainApplication`'s `Integer.valueOf` change from the recipe was kept as-is.

### Test coverage added for the second endpoint

The existing specs only exercised `/download/{uuid}/{filename}`; `/download/{uuid}` (the
redirect endpoint) had no coverage at all. Four Spock features were added so both endpoints are
covered by recorded tests for `GET` and `HEAD`: 301 + `Location` on `GET`, 301 + `Location` on
`HEAD`, 304 when the client sends a matching `If-None-Match`, and 404 for an unknown UUID. New
URLs are built in a helper method rather than a `static final` field, to stay clear of the
Groovy compile-time constant folding described above.

## Verification

- `./mvnw clean verify` → BUILD SUCCESS, `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`,
  followed by `spring-boot:repackage`.
- The specs boot the full `@SpringBootApplication` context (auto-configuration + actuator) under
  `MockMvc`, covering `GET`/`HEAD` on both `/download/{uuid}` and `/download/{uuid}/{filename}`,
  404, redirect `Location`, ETag/`If-None-Match`, `If-Modified-Since`, `Content-Length` and
  `Content-Type`. The application itself was not started (per instructions).

## Spring Boot 2.7 behaviour review (1.2.3 → 2.7.18)

- **Property names: nothing to migrate.** The project has no `application.properties` or
  `application.yml` (only `src/main/resources/logback.xml`), and no `@Value`/`@ConfigurationProperties`
  in the source, so none of the 1.x → 2.x property renames apply.
- **Actuator exposure changed and is left at the secure 2.x default.** Boot 1.2.3 exposed its
  endpoints at the context root (`/health`, `/info`, `/metrics`, `/env`, `/beans`, `/mappings`,
  `/dump`, …); Boot 2.x moves them under `/actuator` and web-exposes **only** `health` — the
  context log confirms "Exposing 1 endpoint(s) beneath base path '/actuator'". This was left as
  the default deliberately rather than re-exposing `env`/`beans`/`dump` publicly. If a consumer
  depended on the old endpoints, opt in explicitly with
  `management.endpoints.web.exposure.include=health,info,metrics` (and keep it behind auth).
- **MVC behaviour relied on by this app is unchanged**: `HttpMethod` and `@PathVariable UUID`
  argument resolution, `@RequestHeader(...) Optional<T>` (including `String` → `Date`
  conversion for `If-Modified-Since`), and `ResponseEntity<Resource>` with
  `InputStreamResource` all still work on Spring 5.3 — verified by the 16 passing specs rather
  than by inspection.
- **The one API that did break** was `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])`
  (removed in Spring 5); see the source fixes above.
- `dependency:tree` shows a single, consistent javax stack: Boot 2.7.18, Spring 5.3.31,
  Spring Test 5.3.31, Groovy 3.0.19, Spock 2.3, JUnit Platform 1.8.2. No `jakarta.*` anywhere.

## Next steps

- **Runtime validation:** `ENABLE_RUNTIME_VALIDATION` was not set in this cycle, so the
  smoke-start gate did not run. The build now produces an executable Boot jar, so re-running
  with `ENABLE_RUNTIME_VALIDATION=true` should be able to start the app and confirm it boots on
  Java 17. Context startup itself is already exercised by the specs.
- **Latent test flakiness (not a current failure):** `should not return file if wasn't modified
  recently` sends `If-Modified-Since` truncated to whole seconds (RFC 1123), while
  `FileSystemPointer.modifiedAfter` compares against a millisecond-precision file timestamp. If
  `download.txt` is ever copied with a non-zero millisecond part, the client time is "before"
  last-modified and the endpoint returns 200 instead of 304. The HTTP-correct fix is to truncate
  both sides to seconds in `FileSystemPointer.modifiedAfter`; deferred because the behaviour is
  pre-existing and currently passing.
- **Actuator exposure decision for the product owner:** the review above leaves Boot 2.x's
  secure default in place (only `/actuator/health`). Someone who knows the deployment needs to
  confirm no dashboard or probe depended on the old root-level 1.x endpoints.
- **Deferred dependency bumps** (left alone deliberately, all build and run fine): `guava 18.0`
  (uses the deprecated `Files.hash` and Guava `Optional.transform/or` in
  `ExistingFile.toMediaType`, which changed in later Guava), `commons-io 2.4` (only
  `FileUtils.ONE_MB`), and `commons-codec 1.17.2`, which is declared but **unused** in the
  source and could simply be dropped.
- `FileSystemStorage` is still the stub that returns `logback.xml` for any UUID (pre-existing,
  flagged in its own javadoc).
