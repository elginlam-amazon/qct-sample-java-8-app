# Java 17 Upgrade — Iteration 2 Executive Report  
  
## Executive Summary  
  
- 🎯 This iteration upgraded the `download-server` application from **Java 8 / Spring Boot 1.2.3.RELEASE** to **Java 17 / Spring Boot 2.7.18** (javax namespace track, Spring Framework 5.3.x via BOM)  
- 🤖 OpenRewrite applied the `com.amazonaws.java.migrate.UpgradeToJava17` recipe, updating compiler configuration and one deprecated API; the Spring Boot upgrade step was skipped by the pipeline (`springBootTargetVersion=none`) and was completed entirely by the Kiro CLI build-fix pass  
- 🔍 A silent test gap was discovered and fixed: all 12 Spock tests were never being compiled or executed in the original project; they now run and pass  
- ✅ Post-upgrade verification build: **SUCCESS** — 12 tests run, 0 failures, 0 errors, 0 skipped  
- ⚠️ Application runtime behaviour is **unverified**: the smoke-start tier was skipped (opt-in only); it is not known whether the application boots or serves requests correctly  
- 🕐 Transformation completed in **15 minutes**; estimated **300 minutes** of developer time saved  
  
---  
  
## Application Changes  
  
### Build configuration (`pom.xml`)  
- 🔼 **Spring Boot parent**: `1.2.3.RELEASE` → `2.7.18`; this brings Spring Framework 5.3.x, Tomcat 9.x (javax servlet namespace), and JUnit 5 / JUnit Platform via BOM management  
- 🗑️ **Removed** stale `<spring.version>4.1.1.RELEASE</spring.version>` property  
- 🗑️ **Removed** HTTP milestone repository (`http://repo.spring.io/milestone/`) — no longer needed for GA releases  
- 🔼 `maven-compiler-plugin`: `3.0` → `3.16.0`; compiler configuration migrated from `<source>1.8><target>1.8>` to `<release>17</release>`  
- ➕ `org.codehaus.gmavenplus:gmavenplus-plugin:3.0.2` added (build scope) — Groovy test sources were silently not compiled or run before this addition; the plugin compiles `DownloadControllerSpec.groovy` using Groovy 4.0.4 (pulled transitively by Spock)  
- ➕ `org.apache.maven.plugins:maven-surefire-plugin:3.5.2` added (build scope, overriding BOM-managed 2.22.2) — Surefire 2.x does not support JUnit Platform, which Spock 2.x requires; also adds `**/*Spec` to test class includes so Groovy-compiled spec classes are discovered  
- 🔼 `org.spockframework:spock-spring`: `1.0-groovy-2.4` → `2.3-groovy-4.0` (test scope)  
- 🔼 `org.spockframework:spock-core`: `1.0-groovy-2.4` → `2.3-groovy-4.0` (test scope)  
- 🔼 `com.google.guava:guava`: `18.0` → `33.3.0-jre` (compile scope)  
- 🔼 `commons-codec:commons-codec`: `1.10` → `1.17.2`  
- 🗑️ `cglib:cglib-nodep:3.1` removed — Spring 5.3 bundles its own repackaged CGLIB; this standalone artifact is redundant and would cause split-classloader issues at runtime  
- 🗑️ `org.codehaus.groovy:groovy-all:2.4.3` removed — replaced by Groovy 4.0.x (org.apache.groovy groupId) pulled transitively by Spock 2.3-groovy-4.0  
- 🗑️ 10 explicit `org.springframework:*` dependencies removed (`spring-beans`, `spring-context`, `spring-context-support`, `spring-webmvc`, `spring-web`, `spring-aop`, `spring-core`, `spring-expression`, and duplicate `spring-test` × 2 declarations) — all are now managed by the Spring Boot 2.7.18 BOM at Spring Framework 5.3.x; explicit pinning of an older version was creating version conflicts  
  
### Source files  
- 📄 `src/main/java/com/nurkiewicz/download/MainApplication.java` — 1 change (OpenRewrite)  
- 📄 `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` — API fix (Kiro CLI)  
- 📄 `src/test/java/com/nurkiewicz/download/FileExamples.java` — test fixture fix (Kiro CLI)  
- 📄 `summary.md` — added (new file)  
  
---  
  
## Tools Used  
  
- ☕ **Java SDK**: Java 17 (Amazon Corretto), target `--release 17`  
- 🔧 **OpenRewrite**: `rewrite-maven-plugin:6.42.0`, recipe `com.amazonaws.java.migrate.UpgradeToJava17`  
- 🤖 **Amazon Kiro CLI**: `kiro-cli 3.10.0`, model `claude-sonnet-4.6` — completed the Spring Boot upgrade, test infrastructure setup, and all code fixes that OpenRewrite did not cover  
  
---  
  
## Code Changes  
  
### `src/main/java/com/nurkiewicz/download/MainApplication.java` — applied by OpenRewrite  
- 🔄 `new Integer("1234")` → `Integer.valueOf("1234")` via `PrimitiveWrapperClassConstructorToValueOf` recipe — the deprecated `Integer(String)` constructor is removed in Java 17  
  
### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` — applied by Kiro CLI  
- 🔄 Override method signature changed from Spring 4.x `generateETagHeaderValue(byte[] bytes)` to Spring 5.x `generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException`  
- 🔄 Body updated to read the stream with `inputStream.readAllBytes()` (available since Java 9) before hashing; `InputStream` and `IOException` imports added  
- ⚠️ The class resides in package `org.springframework.web.filter` (a Spring Framework package) — this was pre-existing and was not changed in this iteration  
  
### `src/test/java/com/nurkiewicz/download/FileExamples.java` — applied by Kiro CLI  
- 🔄 `TXT_FILE_UUID`: `UUID.randomUUID()` → `UUID.fromString("11111111-1111-1111-1111-111111111111")`  
- 🔄 `NOT_FOUND_UUID`: `UUID.randomUUID()` → `UUID.fromString("99999999-9999-9999-9999-999999999999")`  
- 🐛 **Root cause fixed**: Groovy 4.x evaluates `static final String` field initializers at **compile time** and stores the result as a JVM `ConstantValue` attribute (no `<clinit>` method is generated). With `UUID.randomUUID()`, the UUID baked into `DownloadControllerSpec.class` at groovyc compile time differed from the UUID produced by `FileExamples` at test runtime, causing `FileStorageStub.findFile()` to always return `Optional.empty()` and 11 of 12 tests to return HTTP 404. Fixed UUIDs ensure the compile-time constant matches the runtime field value  
  
---  
  
## Risks  
  
### 🔴 Application runtime behaviour unverified  
- The smoke-start tier was skipped (`Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)`)  
- It is unknown whether the application boots, whether Spring Boot 2.7's auto-configuration initialises all beans correctly, or whether the HTTP endpoints respond correctly under load  
- **Action required**: run the application against a staging environment before promoting to production  
  
### 🟡 Deprecated Guava APIs in production code (`FileSystemPointer.java`)  
- The post-upgrade build emits: `FileSystemPointer.java uses or overrides a deprecated API`  
- `com.google.common.io.Files.hash(File, HashFunction)` and `com.google.common.base.Optional.transform()/.or()` are deprecated in Guava 33.x; they remain functional but may be removed in a future Guava major version  
- `FileSystemPointer` is described in source comments as a stub implementation; replace with the production `FileStorage` before promoting  
  
### 🟡 `Sha512ShallowEtagHeaderFilter` resides in a Spring Framework package  
- The class lives in `org.springframework.web.filter`, a package owned by Spring Framework  
- This is a pre-existing condition; it is not a regression introduced by this upgrade  
- Placing application code in framework packages can cause split-package issues with the Java module system in future JDK versions  
  
### 🟡 Groovy 4.x `static final String` compile-time constant behaviour  
- Groovy 4.x evaluates `static final String` field initialisers at compile time and inlines the result as a JVM `ConstantValue`; this differs from Groovy 2.4 and from Java  
- Any Groovy test class that uses a `static final String` whose value is derived from a runtime expression (e.g. `UUID.randomUUID()`, current time, or a mutable static) will exhibit the same UUID-mismatch bug after the Groovy upgrade  
- Audit all Groovy test classes for this pattern if the codebase is expanded  
  
### 🟢 No classloader-conflict risk from added dependencies  
- `gmavenplus-plugin:3.0.2` and `maven-surefire-plugin:3.5.2` are build-scope plugins with no effect on the application or test runtime classpath  
- Groovy 4.0.4 (org.apache.groovy, pulled by Spock 2.3-groovy-4.0) is test-scoped only  
- `cglib:cglib-nodep:3.1` was removed; the Spring Boot BOM supplies the compatible repackaged CGLIB via `spring-core`, eliminating the previous risk of two incompatible CGLIB versions on the classpath  
  
### 🟢 Spring version compatibility confirmed (static check)  
- Runtime validation reports: `OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it)`  
- Spring Framework version is managed by the Spring Boot 2.7.18 BOM (resolves to Spring 5.3.x), which supports Java 17 bytecode (class-file version 61)  
  
---  
  
## Time Savings  
  
| Metric | Value |  
|---|---|  
| ⏱️ Transformation duration | **15 minutes** |  
| 💰 Estimated developer time saved | **300 minutes (5 hours)** |  
  
- The largest share of the 300-minute saving comes from diagnosing the Groovy 4.x compile-time constant bug (bytecode-level `ConstantValue` attribute inspection required) and setting up the full Spring Boot 1.x → 2.7 migration with Spock 2.x and GMavenPlus  
  
---  
  
## Next Steps  
  
### Validation  
- 🔲 **Enable and run the smoke-start tier** (`export ENABLE_RUNTIME_VALIDATION=true`) to verify the application boots under Spring Boot 2.7.18 before this branch is merged  
- 🔲 **Deploy to a staging environment** and exercise the `/download/{uuid}` and `/download/{uuid}/{filename}` endpoints, including ETag and `If-Modified-Since` caching behaviour, with real files  
- 🔲 **Replace `FileSystemStorage` stub** with the production `FileStorage` implementation; `FileSystemStorage` is annotated `@Profile("!test")` and exists as a placeholder that returns `logback.xml` for any UUID  
  
### Code quality  
- 🔲 **Migrate deprecated Guava APIs** in `FileSystemPointer.java`: replace `com.google.common.io.Files.hash()` with `com.google.common.io.MoreFiles` or `Files.asByteSource(file).hash(hashFunction)`, and migrate `com.google.common.base.Optional` usages to `java.util.Optional`  
- 🔲 **Move `Sha512ShallowEtagHeaderFilter`** out of the `org.springframework.web.filter` package and into the application's own package to avoid any future split-package conflict  
- 🔲 **Audit remaining Groovy test files** for `static final String` fields whose values derive from runtime expressions — Groovy 4.x will inline them as compile-time constants  
- 🔲 **Review Actuator endpoint exposure**: Spring Boot 2.7.18 defaults differ from 1.2.3; verify that only intended actuator endpoints are exposed in production (`management.endpoints.web.exposure.*`)

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 15 minute(s)
- ⏳ Estimated time saved: 300 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 24.14  
Includes 0.47 for job setup (startup smoke test and knowledge-base indexing).  
