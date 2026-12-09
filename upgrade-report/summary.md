# Java 17 Upgrade — Iteration 2 Executive Report  
**Project:** `com.nurkiewicz.download:download-server`  
**Branch:** `e2e-mxfwinwkd229-orq-upgrade-itr-2`  
**Java target:** 17 · **Spring path:** javax (Spring Boot 2.7, non-jakarta)  
  
---  
  
## 1. Executive Summary  
  
This iteration upgraded `download-server` from **Java 8 / Spring Boot 1.2.3.RELEASE / Spring Framework 4.1.x** to **Java 17 / Spring Boot 2.7.18 (Spring Framework 5.3.x, javax namespace)**. OpenRewrite handled the Java-version bump and a small number of code-modernisation rules; Kiro CLI resolved four blocking issues that the automated recipe could not reach: a missing Groovy compilation pipeline that silently suppressed all 12 Spock tests, an incompatible Spring Boot / ASM stack, an API-signature break in a test filter, and a cross-classloader UUID mismatch that caused 11 of 12 tests to fail once they could actually run.  
  
- 🟢 **Post-upgrade verification build: SUCCESS**  
- 🟢 **Automated tests: 12 / 12 passed, 0 failed, 0 skipped**  
- ⚠️ **Application runtime behaviour is unverified**: the smoke-start tier was skipped (opt-in disabled); whether the application actually boots and serves requests on Java 17 has not been confirmed in this iteration.  
- ⚠️ **Deprecation warning** remains in `FileSystemPointer.java` (uses a deprecated Guava API; compile warning only, not an error — see Risks).  
- 🔵 **Transformation duration:** 12 minutes · **Estimated time saved:** 180 minutes  
  
---  
  
## 2. Application Changes  
  
### pom.xml  
- 🔼 **Spring Boot parent** `1.2.3.RELEASE` → `2.7.18` — the last javax/Spring-5.3 Boot release with full Java 17 support; Spring Framework version is now managed by the Boot BOM at 5.3.x.  
- ➕ **`gmavenplus-plugin` 3.0.2** added (build plugin) — compiles the previously-invisible Groovy Spock specifications in `src/test/groovy` via the `addTestSources` + `compileTests` goals.  
- 🔼 **`maven-surefire-plugin`** `2.17` → `3.5.2` — enables the JUnit Platform provider (required by Spock 2.x); `**/*Spec.class` added to `includes` so `DownloadControllerSpec` is discovered.  
- 🔼 **`maven-compiler-plugin`** `3.0` → `3.13.0`; `<source>/<target>` replaced with `<release>17</release>` using `${java.version}`.  
- 🔼 **`spock-core`** `1.0-groovy-2.4` → `2.3-groovy-4.0`; **`spock-spring`** `1.0-groovy-2.4` → `2.3-groovy-4.0` (Spock 2.x uses JUnit 5 Platform natively and supports Java 17).  
- ➕ **`org.apache.groovy:groovy` 4.0.21** added (`test` scope) — explicit Groovy 4 runtime for GMavenPlus compilation consistency.  
- 🔼 **`guava`** `18.0` → `33.3.1-jre` — Java 17 / JPMS–compatible JRE variant.  
- 🔼 **`commons-io`** `2.4` → `2.17.0`; **`commons-codec`** `1.10` → `1.17.2`.  
- ➖ **Removed:** `cglib:cglib-nodep 3.1` — Spring Framework 5.3 (via Boot BOM) bundles its own repackaged cglib; standalone jar is redundant and would conflict.  
- ➖ **Removed:** all 10 explicit `org.springframework:spring-*` declarations at version `4.1.6.RELEASE` — now fully managed by the Spring Boot 2.7.18 BOM.  
- ➖ **Removed:** duplicate `org.springframework:spring-test` declaration (caused Maven model warning).  
- ➖ **Removed:** `org.codehaus.groovy:groovy-all 2.4.3` — replaced by `org.apache.groovy:groovy 4.0.21`.  
- ➖ **Removed:** Spring milestone repository (`http://repo.spring.io/milestone/`) — all Boot 2.7 / Spring 5.3 artifacts are in Maven Central.  
- ➖ **Removed:** `<spring.version>` property (`4.1.1.RELEASE`) — Spring version is now BOM-managed.  
  
### `src/main/java/com/nurkiewicz/download/MainApplication.java` *(OpenRewrite)*  
- 🔧 `new Integer("1234")` → `Integer.valueOf("1234")` — deprecated constructor removed by `PrimitiveWrapperClassConstructorToValueOf` recipe.  
  
### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
- 🔧 `generateETagHeaderValue(byte[] bytes)` → `generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException` — Spring changed the override point from a byte-array to a streaming API in Spring 4.2; the old signature no longer exists in Spring 5.3.  `ByteStreams.toByteArray(inputStream)` reads the stream before hashing.  
  
### `src/test/java/com/nurkiewicz/download/FileExamples.java`  
- 🔧 `UUID.randomUUID()` → `UUID.fromString("11111111-1111-1111-1111-111111111111")` for `TXT_FILE_UUID`; `UUID.randomUUID()` → `UUID.fromString("22222222-2222-2222-2222-222222222222")` for `NOT_FOUND_UUID`.  Spring Boot 2.7's `SpringBootContextLoader` triggers `SpringApplication.run()`, which creates the application context through a different classloader path than the Spock test runner; `UUID.randomUUID()` produced different values in each context, so all 11 UUID-keyed lookups in `FileStorageStub` failed.  `UUID.equals()` is value-based, so fixed-string constants compare equal across classloader boundaries.  
  
---  
  
## 3. Tools Used  
  
- ☕ **JDK:** Java 17 (Amazon Corretto), target `--release 17`  
- 🔄 **OpenRewrite:** `rewrite:6.42.0`, recipe `com.amazonaws.java.migrate.UpgradeToJava17` — applied `UpdateMavenProjectPropertyJavaVersion`, `UseMavenCompilerPluginReleaseConfiguration`, `UpgradePluginVersion` (compiler plugin), `UpgradeDependencyVersion` (commons-codec), and `PrimitiveWrapperClassConstructorToValueOf`  
- 🤖 **Amazon Kiro CLI:** `kiro-cli 3.10.0`, model `claude-sonnet-4.6` — build-fix and dependency-reconciliation pass  
  
---  
  
## 4. Code Changes  
  
| File | Who | Change |  
|---|---|---|  
| `pom.xml` | OpenRewrite | Added `java.version=17`; `<source>/<target>` → `<release>`; compiler plugin 3.0 → 3.13.0; commons-codec 1.10 → 1.17.2 |  
| `pom.xml` | Kiro CLI | Spring Boot parent 1.2.3 → 2.7.18; added gmavenplus-plugin 3.0.2, surefire 3.5.2, groovy 4.0.21; spock 1.0 → 2.3-groovy-4.0; guava 18.0 → 33.3.1-jre; commons-io 2.4 → 2.17.0; removed cglib-nodep, 10× spring-*, groovy-all, duplicate spring-test, milestone repo |  
| `MainApplication.java` | OpenRewrite | `new Integer("1234")` → `Integer.valueOf("1234")` |  
| `Sha512ShallowEtagHeaderFilter.java` | Kiro CLI | Override method signature updated from `generateETagHeaderValue(byte[])` to `generateETagHeaderValue(InputStream, boolean) throws IOException`; body updated to drain stream via `ByteStreams.toByteArray()` |  
| `FileExamples.java` | Kiro CLI | Both `UUID.randomUUID()` calls replaced with deterministic `UUID.fromString(…)` constants to survive Spring Boot 2.7 classloader isolation |  
  
---  
  
## 5. Dependencies  
  
### ➕ Added  
| Dependency | Version | Scope | Notes |  
|---|---|---|---|  
| `org.apache.groovy:groovy` | 4.0.21 | `test` | Groovy 4 runtime for GMavenPlus; test-scoped, not packaged in application JAR — no classloader conflict risk |  
| `org.codehaus.gmavenplus:gmavenplus-plugin` | 3.0.2 | build plugin | Compiles `src/test/groovy`; build-time only, not in runtime classpath |  
| `org.apache.maven.plugins:maven-surefire-plugin` | 3.5.2 | build plugin | JUnit Platform provider for Spock 2.x; build-time only |  
  
### ➖ Removed  
| Dependency | Version |  
|---|---|  
| `org.springframework:spring-test` | 4.1.6.RELEASE (×2, duplicate) |  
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
  
### 🔼 Upgraded  
| Dependency | From | To |  
|---|---|---|  
| `org.springframework.boot:spring-boot-starter-parent` | 1.2.3.RELEASE | 2.7.18 |  
| `org.spockframework:spock-core` | 1.0-groovy-2.4 | 2.3-groovy-4.0 |  
| `org.spockframework:spock-spring` | 1.0-groovy-2.4 | 2.3-groovy-4.0 |  
| `org.springframework.boot:spring-boot-starter-web` | 1.2.3.RELEASE | managed by Boot 2.7.18 BOM |  
| `org.springframework.boot:spring-boot-starter-actuator` | 1.2.3.RELEASE | managed by Boot 2.7.18 BOM |  
| `org.springframework.boot:spring-boot-starter-test` | 1.2.3.RELEASE | managed by Boot 2.7.18 BOM |  
| `com.google.guava:guava` | 18.0 | 33.3.1-jre |  
| `commons-io:commons-io` | 2.4 | 2.17.0 |  
| `commons-codec:commons-codec` | 1.10 | 1.17.2 |  
| `org.apache.maven.plugins:maven-compiler-plugin` | 3.0 | 3.13.0 |  
  
---  
  
## 6. Risks  
  
- ⚠️ **Application startup unverified** — the smoke-start tier was not enabled (`ENABLE_RUNTIME_VALIDATION` not set). The static check passed (`OK (static): no Java-17-incompatible Spring detected`), confirming no old Spring version remains pinned in a build file. However, whether the application actually boots, registers its MVC routes, and serves download requests on JDK 17 has not been confirmed. Manual or CI-based boot verification is required before promoting to any environment.  
- ⚠️ **Deprecated Guava API in `FileSystemPointer.java`** — the post-upgrade compiler reports `uses or overrides a deprecated API`. `com.google.common.io.Files.hash()` was marked `@Beta`/deprecated in Guava 25; it still compiles and functions in 33.3.1-jre but may be removed in a future Guava major release. No functional impact today; a follow-up refactor to `com.google.common.io.Files.asByteSource(file).hash(hashFn)` is recommended.  
- ⚠️ **Zero tests ran before this upgrade** — the Spock test suite (12 specs) was silently skipped in every previous build because no Groovy compilation plugin was configured. There is no pre-upgrade test baseline to compare against; the 12 green tests represent coverage being observed for the first time, not regression confirmation.  
- ⚠️ **Spring Boot 2.7 is EOL** — Boot 2.7.x reached end-of-life in November 2023. It is the correct interim target on the javax / non-jakarta path for Java 17, but further migration to Spring Boot 3.x (jakarta namespace) will be required to remain on a supported framework line.  
- 🔵 **`FileExamples` fixed UUIDs** — replacing `UUID.randomUUID()` with hard-coded constants is a correct fix for the classloader isolation issue, but future contributors must not revert these to random values without understanding the Spring Boot `SpringBootContextLoader` classloader context.  
  
---  
  
## 7. Time Savings  
  
- ⏱️ **Transformation duration:** 12 minutes  
- 💡 **Estimated developer time saved:** 180 minutes (~3 hours)  
  - Diagnosing the silently-skipped Groovy test suite and configuring GMavenPlus correctly (~30 min)  
  - Spring Boot 1.x → 2.7.x dependency reconciliation: removing stale explicit Spring artifacts, cglib, selecting the right Spock/Groovy version pairing (~60 min)  
  - Tracing the `Sha512ShallowEtagHeaderFilter` API break to Spring's 4.2-era signature change (~10 min)  
  - Diagnosing the classloader UUID mismatch — 11/12 tests returning 404 for a subtle cross-context classloader isolation issue introduced by `SpringBootContextLoader` — and arriving at the value-based fix (~60 min)  
  - Validation and iteration (~20 min)  
  
---  
  
## 8. Next Steps  
  
- 🔲 **Enable runtime validation** — set `ENABLE_RUNTIME_VALIDATION=true` and re-run the validation gate to confirm the application boots on JDK 17 and the `/download/{uuid}/{filename}` endpoint responds correctly.  
- 🔲 **Fix deprecated Guava `Files.hash()` in `FileSystemPointer.java`** — replace `com.google.common.io.Files.hash(target, Hashing.sha512())` with `com.google.common.io.Files.asByteSource(target).hash(Hashing.sha512())` to clear the compiler deprecation warning.  
- 🔲 **Migrate to Spring Boot 3.x (jakarta namespace)** — Boot 2.7 is EOL; plan a follow-up iteration targeting Spring Boot 3.2+ to move off the javax namespace and onto a supported framework line.  
- 🔲 **Add a pre-upgrade test inventory gate** — this iteration revealed that 100% of test coverage was invisible before the upgrade. Enforce Groovy compilation (and Surefire JUnit Platform provider) in the baseline build check to prevent silent test suppression in future iterations.  
- 🔲 **Review Guava `Optional` usage in `ExistingFile.java`** — `com.google.common.base.Optional.transform()` and `.or(T)` are deprecated in Guava 33.x in favour of `java.util.Optional`; migrate to Java's native `Optional.map()` / `.orElse()` for long-term maintainability.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 12 minute(s)
- ⏳ Estimated time saved: 180 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 20.14  
Includes 0.50 for job setup (startup smoke test and knowledge-base indexing).  
