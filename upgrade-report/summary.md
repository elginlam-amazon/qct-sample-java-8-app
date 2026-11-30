# Java 17 Upgrade — Iteration 2 Executive Report  
  
## Executive Summary  
  
🎯 This iteration successfully upgraded the `download-server` Spring Boot application from **Java 8 / Spring Boot 1.2.3.RELEASE** to **Java 17 / Spring Boot 2.7.18**, the last javax-namespace-compatible release line. OpenRewrite applied the `UpgradeToJava17` recipe to set the compiler target and fix a deprecated API call; the Kiro CLI build-fix pass then completed the work: upgrading the Spring Boot parent, replacing a Java-17-incompatible Groovy 2.4 / Spock 1.x test stack with Groovy 3.0 / Spock 2.3, adding a missing Groovy compiler plugin (which had silently prevented all Spock tests from running), and resolving three Spring 5.x incompatibilities in the application and test code. The post-upgrade build passes with **12/12 tests, zero failures**. The application's runtime behaviour is **not verified**: the smoke-start tier was skipped (opt-in) and no live boot was performed in this iteration.  
  
---  
  
## Application Changes  
  
- 📦 **5 files changed** — 160 insertions, 103 deletions  
- 🗂️ Files on branch: `pom.xml`, `src/main/java/com/nurkiewicz/download/MainApplication.java`, `src/test/java/com/nurkiewicz/download/FileExamples.java`, `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`, `summary.md`  
- 🔇 **Pre-existing silent failure fixed**: `DownloadControllerSpec` (the only test class) was never compiled or executed before this iteration — the pom contained no Groovy compiler plugin, so every test run silently produced zero test executions  
  
---  
  
## Tools Used  
  
- ☕ **Java SDK**: JDK 17 (`javac [debug parameters release 17]`, confirmed in post-upgrade-verification.log)  
- 🔧 **OpenRewrite**: `rewrite:6.42.0` with recipe `com.amazonaws.java.migrate.UpgradeToJava17`  
- 🤖 **Amazon Kiro CLI**: `kiro-cli 2.35.1`, model `claude-sonnet-4.6`, 1 attempt on iteration 2 build-fix pass  
  
---  
  
## Code Changes  
  
### `pom.xml`  
- ➕ Added `<java.version>17</java.version>` property (OpenRewrite `UpdateMavenProjectPropertyJavaVersion`)  
- 🔄 `maven-compiler-plugin` 3.0 → 3.16.0; `<source>1.8</source><target>1.8</target>` replaced with `<release>${java.version}</release>` (OpenRewrite `UseMavenCompilerPluginReleaseConfiguration` + `UpgradePluginVersion`)  
- 🔄 `spring-boot-starter-parent` 1.2.3.RELEASE → **2.7.18** (Kiro)  
- ➖ Removed `<spring.version>4.1.1.RELEASE</spring.version>` property; removed all 10 explicit `org.springframework:spring-*:4.1.6.RELEASE` dependency declarations — now version-managed by the Spring Boot 2.7.18 BOM (Kiro)  
- ➖ Removed `cglib:cglib-nodep:3.1` — cglib is bundled inside `spring-core` since Spring 4.3 (Kiro)  
- ➖ Removed duplicate `org.springframework:spring-test:4.1.6.RELEASE` declaration (Kiro)  
- ➖ Removed `commons-codec:commons-codec:1.10` explicit version; now BOM-managed (OpenRewrite first bumped to 1.17.x; Kiro removed the pin, deferring to BOM)  
- ➖ Removed the `http://repo.spring.io/milestone/` repository — no longer needed (Kiro)  
- ➖ Removed `org.codehaus.groovy:groovy-all:2.4.3`; replaced with `org.codehaus.groovy:groovy` (test scope, BOM-managed at 3.0.21) (Kiro)  
- 🔄 `spock-core` and `spock-spring` 1.0-groovy-2.4 → **2.3-groovy-3.0** (Kiro)  
- ➕ Added `gmavenplus-plugin:3.0.2` with `compileTests` goal — compiles `src/test/groovy` sources (Kiro)  
- ➕ Added `maven-surefire-plugin` with `**/*Spec*` include pattern so `DownloadControllerSpec` is discovered (Kiro)  
  
### `src/main/java/com/nurkiewicz/download/MainApplication.java`  
- ➖ Removed `new Integer("1234")` (deprecated constructor); (OpenRewrite `PrimitiveWrapperClassConstructorToValueOf`)  
- ➕ Added `httpDateStringConverter()` `@Bean` returning an anonymous-class `Converter<String, Date>` that parses RFC 1123 HTTP date strings via `DateTimeFormatter.RFC_1123_DATE_TIME` (Kiro). An anonymous class is required rather than a lambda so that Spring can resolve the `<String, Date>` type parameters at runtime via `Class.getGenericInterfaces()`. This enables `@RequestHeader("If-Modified-Since") Optional<Date>` in `DownloadController` to bind correctly — Spring 5.x has no built-in `String → Date` converter for the HTTP date format.  
  
### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
- 🔄 Override changed from `generateETagHeaderValue(byte[] bytes)` → `generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException` (Kiro). Spring 5.0 removed the `byte[]`-based variant; the new implementation calls `inputStream.readAllBytes()` then hashes with `Hashing.sha512()`, and prefixes `W/` when `isWeak` is true.  
  
### `src/test/java/com/nurkiewicz/download/FileExamples.java`  
- 🔄 `TXT_FILE_UUID`: `UUID.randomUUID()` → `UUID.fromString("11111111-0000-0000-0000-000000000001")` (Kiro)  
- 🔄 `NOT_FOUND_UUID`: `UUID.randomUUID()` → `UUID.fromString("22222222-0000-0000-0000-000000000002")` (Kiro)  
- 🐛 **Root-cause fix**: Spring Boot 2.7.x + `@ContextConfiguration(classes=[MainApplication])` triggers `SpringBootContextLoader`, which initialises the Spring application context under a different class loader than the Groovy/Spock runner. `FileExamples` was therefore initialised twice — each call to `UUID.randomUUID()` produced a different value — so `FileStorageStub`'s UUID comparison never matched the URL the test constructed, causing all 11 file-serving tests to return 404. Fixed UUIDs are identical regardless of which class loader initialises the class.  
  
---  
  
## Dependencies  
  
### ➕ Added  
| Dependency | Version | Scope | Classloader-conflict risk |  
|---|---|---|---|  
| `org.codehaus.groovy:groovy` | 3.0.21 (BOM-managed) | `test` | ✅ None — test scope only, not packaged in the application JAR |  
| `org.codehaus.gmavenplus:gmavenplus-plugin` | 3.0.2 | build plugin | ✅ None — build-time only |  
| `org.apache.maven.plugins:maven-surefire-plugin` | BOM-managed | build plugin | ✅ None — build-time only |  
  
### ➖ Removed  
| Dependency | Version removed |  
|---|---|  
| `org.springframework:spring-test` | 4.1.6.RELEASE (duplicate declaration) |  
| `cglib:cglib-nodep` | 3.1 |  
| `org.springframework:spring-beans` | 4.1.6.RELEASE |  
| `org.springframework:spring-context` | 4.1.6.RELEASE |  
| `org.springframework:spring-context-support` | 4.1.6.RELEASE |  
| `org.springframework:spring-webmvc` | 4.1.6.RELEASE |  
| `org.springframework:spring-web` | 4.1.6.RELEASE |  
| `org.springframework:spring-aop` | 4.1.6.RELEASE |  
| `org.springframework:spring-core` | 4.1.6.RELEASE |  
| `org.springframework:spring-expression` | 4.1.6.RELEASE |  
| `org.codehaus.groovy:groovy-all` | 2.4.3 |  
  
### 🔄 Upgraded  
| Dependency | From | To |  
|---|---|---|  
| `org.springframework.boot:spring-boot-starter-parent` | 1.2.3.RELEASE | 2.7.18 |  
| `org.spockframework:spock-core` | 1.0-groovy-2.4 | 2.3-groovy-3.0 |  
| `org.spockframework:spock-spring` | 1.0-groovy-2.4 | 2.3-groovy-3.0 |  
| `org.apache.maven.plugins:maven-compiler-plugin` | 3.0 | 3.16.0 |  
| `commons-codec:commons-codec` | 1.10 | BOM-managed (2.7.18 BOM → 1.15) |  
| `org.springframework.boot:spring-boot-starter-web` | 1.2.3.RELEASE | BOM-managed |  
| `org.springframework.boot:spring-boot-starter-actuator` | 1.2.3.RELEASE | BOM-managed |  
| `org.springframework.boot:spring-boot-starter-test` | 1.2.3.RELEASE | BOM-managed |  
  
---  
  
## Risks  
  
- ⚠️ **Runtime behaviour unverified**: The smoke-start tier was skipped (opt-in via `ENABLE_RUNTIME_VALIDATION=true`). Whether the application boots successfully on Java 17 has not been confirmed in this iteration.  
- ⚠️ **Guava 18.0 (2014) remains on the classpath**: This version pre-dates Java 17 formal support. It compiled and all tests passed, but it accesses `sun.misc.Unsafe` APIs (the OpenRewrite run itself logged a `sun.misc.Unsafe::objectFieldOffset` warning from a Guava-dependent library). Runtime behaviour under Java 17 with this version should be validated before production deployment.  
- ⚠️ **`commons-io:2.4` (2012) remains unchanged**: Not upgraded in this iteration; it compiles cleanly but its Java 17 runtime compatibility is unvalidated beyond the test suite.  
- ℹ️ **`@ContextConfiguration` vs `@SpringBootTest`**: The dual-class-loader issue in `FileExamples` was resolved by switching to deterministic UUID constants. The underlying cause — `@ContextConfiguration(classes=[MainApplication])` with Spring Boot's `SpringBootContextLoader` — remains. Using `@SpringBootTest` is the idiomatic approach for Spring Boot 2.x/3.x tests and would avoid this class-loader split entirely.  
- ℹ️ **Spring Framework version is BOM-managed, not pinned**: The runtime-validation static check confirms no Java-17-incompatible Spring is detected. Spring Framework 5.3.39 is provided by the Spring Boot 2.7.18 parent BOM and is not pinned explicitly in `pom.xml`.  
- ℹ️ **Spock 2.x now runs on the JUnit Platform**: The test infrastructure changed from Spock 1.x (JUnit 4 runner) to Spock 2.x (JUnit 5 / JUnit Platform). The 12 tests all pass, but any project-level CI tooling that referenced JUnit 4 runner classes should be reviewed.  
  
---  
  
## Time Savings  
  
- ⏱️ **Transformation duration**: 14 minutes  
- 💡 **Estimated time saved vs. manual upgrade**: 240 minutes (~4 hours)  
- 🧮 This covers: diagnosing the silently-skipped test suite (~45 min), researching the javax-safe Spring Boot 2.7 upgrade path (~45 min), Spock 1→2 / Groovy 2→3 compatibility research (~30 min), tracking down the Spring 5.x `ShallowEtagHeaderFilter` API break (~20 min), debugging the RFC 1123 date converter and lambda type-erasure failure (~40 min), and isolating the dual-class-loader UUID mismatch (~60 min).  
  
---  
  
## Next Steps  
  
### Validation  
- 🔲 **Enable smoke-start**: run with `ENABLE_RUNTIME_VALIDATION=true` to confirm the application boots under Java 17 before merging  
- 🔲 **Verify ETag behaviour end-to-end**: `Sha512ShallowEtagHeaderFilter` now overrides the Spring 5.x `InputStream`-based variant; confirm ETags are generated and matched correctly in an integration or smoke test against a live instance  
  
### Recommended improvements  
- 🔲 **Migrate test annotations**: Replace `@ContextConfiguration(classes=[MainApplication])` + `@WebAppConfiguration` in `DownloadControllerSpec` with `@SpringBootTest(webEnvironment = MOCK)` — the idiomatic Spring Boot 2.x approach; eliminates the dual-class-loader risk permanently  
- 🔲 **Upgrade Guava**: 18.0 → 32.x (or 33.x) for formal Java 17 support, security patches, and to remove `sun.misc.Unsafe` usage  
- 🔲 **Upgrade commons-io**: 2.4 → 2.17+ for Java 17 idiomatic APIs and security fixes  
- 🔲 **Plan Spring Boot 3.x migration**: Spring Boot 2.7.x (javax) reaches end-of-life; the next iteration can migrate to Spring Boot 3.x (jakarta namespace), which requires the javax→jakarta package rename pass

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 14 minute(s)
- ⏳ Estimated time saved: 240 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 22.42  
Includes 0.54 for job setup (startup smoke test and knowledge-base indexing).  
