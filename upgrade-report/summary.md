# Java 17 Upgrade — Iteration 2 Executive Report  
  
## 1. Executive Summary  
  
- 🎯 This iteration upgraded `download-server` from **Java 8 / Spring Boot 1.2.3.RELEASE** to **Java 17 / Spring Boot 2.7.18** (the last javax-compatible Spring Boot line, the correct target for a Java 17 upgrade that must stay on `javax.*`).  
- 🔧 OpenRewrite applied the `UpgradeToJava17` recipe to set the compiler target, update `maven-compiler-plugin`, upgrade `commons-codec`, and replace one deprecated constructor call. Spring Boot was **not** touched by OpenRewrite (`springBootTargetVersion=none`); all Spring Boot, Groovy, Spock, and test-infrastructure changes were made by the Kiro CLI build-fix pass.  
- ✅ The post-upgrade verification build succeeded with **12 tests run, 0 failures, 0 errors, 0 skipped**.  
- ⚠️ The application's runtime behaviour is **unverified**: the smoke-start tier was not enabled, so it is unknown whether the application starts or serves requests correctly in a live JVM. Manual or CI smoke-testing is required before promoting to any environment.  
- 🕐 Transformation completed in **17 minutes**, estimated to save **240 minutes** of equivalent manual work.  
  
---  
  
## 2. Application Changes  
  
- 📦 **Spring Boot parent** bumped from `1.2.3.RELEASE` to `2.7.18`; all individually pinned Spring Framework artifacts (`spring-core`, `spring-web`, `spring-webmvc`, `spring-beans`, `spring-context`, `spring-context-support`, `spring-aop`, `spring-expression`, `spring-test` ×2) removed — their versions are now managed exclusively by the Spring Boot 2.7 BOM (Spring Framework 5.3.x).  
- 🗑️ `cglib:cglib-nodep:3.1` removed — Spring 5.3 embeds CGLIB inside `spring-core` and the standalone jar caused conflicts.  
- 🔬 Groovy test stack replaced: `groovy-all:2.4.3` (compile scope, Java-17-incompatible) removed; `org.codehaus.groovy:groovy:3.0.21` added in test scope; Spock upgraded from `1.0-groovy-2.4` to `2.3-groovy-3.0` (JUnit 5 Platform engine).  
- 🔨 Build toolchain for tests added: `gmavenplus-plugin:3.0.2` (compiles `src/test/groovy`), `maven-surefire-plugin:3.2.5` (JUnit Platform provider), `junit-platform-launcher` (test scope, required for Surefire 3.x to discover Spock 2.x tests). Surefire configured to include `**/*Spec.class` patterns alongside standard `*Test` patterns.  
- 🗑️ Stale Spring milestone repository (`http://repo.spring.io/milestone/`) removed; Spring Boot 2.7.18 resolves from Maven Central.  
- 📈 `commons-io` bumped `2.4 → 2.15.1`; `guava` bumped `18.0 → 32.1.3-jre`; `commons-codec` bumped `1.10 → 1.17.2` (by OpenRewrite).  
- 🧪 Two test-infrastructure source files updated to reflect Spring Boot 2.7 / Spring 5.x API changes (see Code Changes).  
  
---  
  
## 3. Tools Used  
  
- ☕ **Java SDK**: Amazon Corretto 17 (`javac [debug parameters release 17]` confirmed in post-upgrade-verification.log)  
- 🔄 **OpenRewrite**: `rewrite:6.42.0` with recipe `com.amazonaws.java.migrate.UpgradeToJava17`  
- 🤖 **Amazon Kiro CLI**: `kiro-cli 3.8.2`, model `claude-sonnet-4.6` — build-fix and test-fix pass, 1 attempt  
  
---  
  
## 4. Code Changes  
  
### `pom.xml`  
- ➕ `<java.version>17</java.version>` property added; `<spring.version>4.1.1.RELEASE</spring.version>` removed  
- ➕ `<groovy.version>3.0.21</groovy.version>` and `<spock.version>2.3-groovy-3.0</spock.version>` properties added  
- 🔄 `spring-boot-starter-parent` version: `1.2.3.RELEASE` → `2.7.18`  
- 🔄 `maven-compiler-plugin`: `3.0` with `<source>1.8</source>/<target>1.8</target>` → `3.16.0` with `<release>17</release>` (OpenRewrite: `UseMavenCompilerPluginReleaseConfiguration`)  
- ➕ `gmavenplus-plugin:3.0.2` with `compileTests` goal added to `<build>`  
- ➕ `maven-surefire-plugin:3.2.5` with `**/*Spec.class` and `**/*Spec*.class` includes added to `<build>`  
- 🗑️ 11 explicit `org.springframework:*` dependency blocks removed (spring-beans, spring-context, spring-context-support, spring-webmvc, spring-web, spring-aop, spring-core, spring-expression, spring-test ×2)  
- 🗑️ `cglib:cglib-nodep:3.1`, `groovy-all:2.4.3` dependencies removed  
- 🗑️ Explicit versions removed from `spring-boot-starter-web`, `spring-boot-starter-actuator`, `spring-boot-starter-test`; `spring-test` exclusion removed from `spring-boot-starter-test`  
- 🔄 `commons-io`: `2.4` → `2.15.1`; `commons-codec`: `1.10` → `1.17.2`; `guava`: `18.0` → `32.1.3-jre`  
- 🔄 `spock-core` and `spock-spring`: `1.0-groovy-2.4` → `${spock.version}` (`2.3-groovy-3.0`); `groovy-all` exclusion on `spock-spring` removed  
- ➕ `org.codehaus.groovy:groovy` (test scope), `org.junit.platform:junit-platform-launcher` (test scope) added  
- 🗑️ Spring milestone repository block removed  
  
### `src/main/java/com/nurkiewicz/download/MainApplication.java`  
- 🔄 `new Integer("1234")` → `Integer.valueOf("1234")` (OpenRewrite: `PrimitiveWrapperClassConstructorToValueOf` — deprecated constructor removed in Java 17)  
  
### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
- 🔄 Override signature updated for Spring 5.x API change:  
  - **Before**: `protected String generateETagHeaderValue(byte[] bytes)`  
  - **After**: `protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException`  
  - Implementation now reads the stream via `IOUtils.toByteArray(inputStream)` before hashing with Guava `Hashing.sha512()`; `org.apache.commons.io.IOUtils` import added  
  
### `src/test/java/com/nurkiewicz/download/FileExamples.java`  
- 🔄 `UUID.randomUUID()` replaced with deterministic fixed values for both `TXT_FILE_UUID` and `NOT_FOUND_UUID`:  
  - **Before**: `UUID.randomUUID()` (×2)  
  - **After**: `UUID.fromString("11111111-1111-1111-1111-111111111111")` and `UUID.fromString("22222222-2222-2222-2222-222222222222")`  
  - Root cause: Spring Boot 2.7's `SpringBootContextLoader` runs `SpringApplication.run()` using an independent class loader, causing `FileExamples` to be initialised twice with different random values; `FileStorageStub` received the test's UUID but its own `TXT_FILE_UUID` was a different value, returning 404 for every file-serving test  
  
---  
  
## 5. Risks  
  
- ⚠️ **Application runtime unverified**: The smoke-start tier was skipped (`ENABLE_RUNTIME_VALIDATION` not set). Whether the application boots, connects to its dependencies, and serves HTTP traffic correctly on JDK 17 is unknown. This must be validated in a full integration or staging environment before release.  
- ⚠️ **Deprecated API in `FileSystemPointer.java`**: The post-upgrade build emits `FileSystemPointer.java uses or overrides a deprecated API` (Guava `Files.hash()` or `Hashing.sha512()` deprecation). This compiles and tests cleanly today but should be resolved before the next major Guava upgrade removes the APIs.  
- ⚠️ **Spring Framework version managed by BOM, not pinned**: The runtime-validation static check reports `effective Spring n/a: no build file pins a Spring Framework version`. Spring Framework 5.3.x is managed by the Spring Boot 2.7.18 BOM. This is correct behaviour on the Spring Boot path; however, if a future dependency introduces a conflicting `spring.version` override it could silently downgrade the effective Spring version.  
- ℹ️ **javax namespace preserved**: Spring Boot 2.7.18 is on the `javax.*` line. Any future upgrade to Spring Boot 3.x or Spring Framework 6.x will require a full `javax → jakarta` namespace migration across all source files and configuration.  
- ℹ️ **Spock 2.x / JUnit 5 Platform**: Spock 2.x uses JUnit 5's `PER_METHOD` test lifecycle by default (a new instance per feature method), which differs from Spock 1.x behaviour. If the project adds state-sharing between feature methods in future tests, `@Shared` or `@TestInstance(PER_CLASS)` will need to be applied deliberately.  
- ℹ️ **Test-infrastructure change to `FileExamples`**: Switching from `UUID.randomUUID()` to fixed UUIDs eliminates the class-loader-isolation failure but means test fixture IDs are now predictable constants. If future tests rely on UUID uniqueness across concurrent test runs, the values should be revisited.  
  
---  
  
## 6. Time Savings  
  
- ⏱️ **Transformation duration**: 17 minutes  
- 💰 **Estimated time saved vs. manual upgrade**: **240 minutes** (~4 hours)  
- 🔑 The largest share of time saved is the diagnosis of the class-loader isolation bug (Spring Boot 2.7's `SpringBootContextLoader` reinitialising `FileExamples` in a separate class loader, producing differing `UUID.randomUUID()` values), which would be highly non-obvious to a developer unfamiliar with Spring Boot test context internals.  
  
---  
  
## 7. Next Steps  
  
### Immediate validation  
- 🧪 Enable the runtime smoke-start check (`export ENABLE_RUNTIME_VALIDATION=true`) and re-run the post-upgrade validation to confirm the application boots on JDK 17.  
- 🧪 Run an end-to-end or integration test against the upgraded artifact to verify file-download, ETag, and `If-Modified-Since` HTTP semantics in a live Tomcat/servlet container (Spring Boot 2.7 embeds Tomcat 9.x).  
  
### Code quality follow-up  
- 🔧 Resolve the `FileSystemPointer.java` deprecated-API compiler warning: replace `com.google.common.io.Files.hash(file, hashFunction)` with `com.google.common.io.Files.asByteSource(file).hash(hashFunction)` (Guava's preferred API since 25.1).  
- 🔧 Consider replacing the remaining Guava `Optional` usage in `ExistingFile.toMediaType()` with `java.util.Optional` now that the project targets Java 17; the Guava `Optional.transform().or()` chain is functionally equivalent to `java.util.Optional.map().orElse()`.  
  
### Future upgrade path  
- 🗺️ The next recommended upgrade milestone is **Spring Boot 3.x** (requires a `javax → jakarta` namespace migration across all source and configuration files) paired with a **Java 21** target. These two steps should be planned together since Spring Boot 3.x is the minimum for Java 21 support in this codebase.  
- 🗺️ Groovy 4.x and Spock 2.4-groovy-4.0 should be evaluated at the same time as the Java 21 upgrade (Groovy 3.0.x is the Java 21 floor per the migration knowledge base).

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 17 minute(s)
- ⏳ Estimated time saved: 240 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 27.26  
Includes 0.46 for job setup (startup smoke test and knowledge-base indexing).  
