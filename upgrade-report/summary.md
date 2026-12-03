# 📋 Executive Report — Java 17 Upgrade: `download-server`  
  
**Module:** `com.nurkiewicz.download:download-server:0.0.1-SNAPSHOT` (single Maven module)  
**Baseline commit:** `73556be` · **Iteration:** 2 · **Engine:** `OPENREWRITE_WITH_CLAUDE_CLI`  
**Target path:** Java 17 on the **javax** namespace (`targetVersion=17`, `springBootTargetVersion=none`, `jakartaEeTarget=none`)  
**Wall-clock run:** 02:13:34 → 02:24:07 UTC (~**10.5 minutes**)  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **Outcome: successful.** The application compiles and packages cleanly on Java 17 with **zero compilation errors**, and `mvn clean verify` ends in `BUILD SUCCESS` with **12 tests run, 0 failures, 0 skipped**.  
- 🤖 Work was delivered in two stages: an **OpenRewrite** automated pass (`rewrite-maven-plugin 6.42.0`, recipe `com.amazonaws.java.migrate.UpgradeToJava17`), followed by an **agent-driven build-fix stage** (Claude CLI) that resolved everything the recipe could not reach.  
- 📉 **The automated recipe pass was narrow in effect.** Per the log's own change report and the `SourcesFileResults` data table, it modified exactly **2 files**: `pom.xml` and `MainApplication.java`. All other source files appear in the table only as zero-saving Java-version marker rows — no code was edited in them.  
- ⚠️ **The Spring upgrade was NOT performed by the toolkit.** The log states plainly: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. **No** `Verified: effective Spring Framework version…` line and **no** `WARNING (static): …still < 5.3` line exist anywhere in the log — the Spring verification gate never ran, because Spring was out of scope for this configuration.  
- 🔧 Because Spring Boot 1.2.3 / Spring Framework 4.1.6 **cannot run on Java 17** (Spring 4's CGLIB/ASM cannot read class-file v61), the agent stage completed the framework bump as a prerequisite for a working Java 17 build. This was **independently verified by `mvn dependency:tree`**, which resolves **Spring Boot 2.7.18** and **Spring Framework 5.3.31** across the module.  
- 🧪 **A dormant test suite was resurrected.** `test-inventory/before.json` records `{"files":0,"tests":[]}` and the pre-upgrade build log shows `surefire:2.17:test` executing nothing — the project's Spock specification had **never** been wired into the build. It now compiles and runs, giving the upgrade real behavioural verification instead of a compile-only green light.  
- 🛡️ **Namespace guardrail respected.** No `javax.*` → `jakarta.*` migration was performed; the whole stack remains on the javax line (embedded Tomcat 9.0.83 / Servlet 4).  
  
---  
  
## 2. 🏗️ Application Changes  
  
### Build & framework (`pom.xml`)  
  
- ⬆️ **Parent POM:** `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18** — the last 2.7 release; javax-preserving and Java 17-capable.  
- ⬆️ **Spring Framework:** effectively **4.1.6.RELEASE → 5.3.31** (BOM-resolved, confirmed in `dependency:tree`).  
- 🧹 **Removed 9 hand-pinned `org.springframework:spring-*` 4.1.6.RELEASE dependencies** plus the explicit `1.2.3.RELEASE` versions on the Boot starters — all now BOM-managed, eliminating a mixed/stale version set.  
- 🧹 **Fixed a malformed POM** flagged in every build log: `spring-test` was declared **twice** (`'dependencies.dependency…' must be unique`), a warning Maven noted could break future versions.  
- 🗑️ **Dropped `cglib:cglib-nodep:3.1`** (CGLIB is repackaged inside `spring-core`; the standalone pre-Java-9 jar is a JDK-overlap hazard) and **`spring-context-support`** (unused).  
- 🚫 **Removed the `http://repo.spring.io/milestone/` repository** — Maven 3.9's `maven-default-http-blocker` rejects plain-HTTP repositories, a hard build failure. The log also recorded this repo as unreachable during the OpenRewrite pass.  
- 🔢 **Corrected `maven-compiler-plugin` 3.16.0 → parent-managed 3.10.1.** The recipe's `UpgradePluginVersion` wrote a version that **does not exist**; the `<release>${java.version}</release>` configuration was retained.  
- 📚 **Library bumps:** `commons-io` 2.4 → **2.16.1**; `guava` 18.0 → **32.1.3-jre** (also clears CVE-2023-2976).  
  
### Test stack modernization  
  
- ⬆️ **Groovy:** `groovy-all:2.4.3` (wrongly **compile**-scoped) → BOM-managed `org.codehaus.groovy:groovy` **3.0.19**, test scope. Groovy 2.4 cannot run on Java 17.  
- ⬆️ **Spock:** `1.0-groovy-2.4` → **2.3-groovy-3.0** (`spock-core` + `spock-spring`), now JUnit 5 Platform based.  
- 🔌 **Wired the dead suite in:** added `gmavenplus-plugin:3.0.2` (`compileTests`) and a Surefire `**/*Spec.java` include so `DownloadControllerSpec` actually compiles and executes.  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version / Detail | Role |  
| --- | --- | --- |  
| ☕ **Java SDK (build JVM)** | **Amazon Corretto 17.0.21.1** (aarch64) | Compiled and ran the upgraded module at `release 17` |  
| ☕ **Java SDK (container default)** | Amazon Corretto **25.0.5.1 LTS** on `PATH` | Host runtime; not the build target |  
| 🧰 **Apache Maven** | **3.9.16** (wrapper pinned to 3.9.8) | Build, test, package, dependency analysis |  
| 🔁 **OpenRewrite** | `rewrite-maven-plugin` **6.42.0** | Automated recipe pass — `BUILD SUCCESS` in 32.6 s |  
| 📜 **OpenRewrite recipe** | `com.amazonaws.java.migrate.UpgradeToJava17` | Java-version flip, plugin/property updates, static analysis |  
| 🤖 **Claude CLI (Claude Code)** | **2.1.332** | Automated build-fix and reporting stage |  
| 🧠 **Model** | **`global.anthropic.claude-opus-5`** (Claude Opus 5) | Root-caused and fixed all residual build/test failures |  
| 📖 **Migration knowledge base** | 38 domain docs under `/app/knowledge` | Doc 25 (Spring version targets) drove the Boot 2.7 landing choice |  
  
- 📊 **Resource profile:** peak **958 MB** against a 4 GB cgroup limit, **0 OOM kills**.  
- ⚠️ **Environment caveats logged:** `repo.spring.io` and `repository.apache.org/snapshots` were unreachable during the recipe run, and a terminally-deprecated `sun.misc.Unsafe` call was reported from Caffeine 2.9.3 (an OpenRewrite dependency, not application code).  
  
---  
  
## 4. 🧩 Code Changes  
  
### ✅ Applied by OpenRewrite (2 files — the complete list from the log)  
  
- 📄 `pom.xml` — `UseMavenCompilerPluginReleaseConfiguration` (`source`/`target` 1.8 → `<release>${java.version}</release>`), `UpdateMavenProjectPropertyJavaVersion` (added `java.version=17`), `UpgradePluginVersion` (compiler plugin → 3.16.0), `UpgradeDependencyVersion` (`commons-codec` 1.10 → 1.17.2).  
- 📄 `MainApplication.java` — `PrimitiveWrapperClassConstructorToValueOf`: `new Integer("1234")` → `Integer.valueOf("1234")`, clearing the deprecation warning present in the baseline build.  
  
### 🔧 Applied by the agent build-fix stage  
  
- 🐞 **`Sha512ShallowEtagHeaderFilter.java` — the only compilation error.** `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])` was replaced in Spring 4.3+ by `generateETagHeaderValue(InputStream, boolean isWeak)`; the `@Override` therefore no longer resolved. Migrated to the new signature and taught it to honour the weak-ETag flag. SHA-512 behaviour unchanged.  
- 🐞 **`FileExamples.java` — root cause of 11 of 12 test failures.** The Groovy compiler **inlines `static final` constants at compile time**, so it baked one random `TXT_FILE_UUID` into the compiled spec while `FileStorageStub` generated a different one at runtime — every request 404'd. Diagnosed across five instrumented build cycles (classloader identity + `<clinit>` tracing) and fixed by dropping `final` from the three fixture fields. **No assertion was changed, relaxed, skipped or deleted.**  
- 🧼 **`FileSystemPointer.java`** — `Files.hash(file, hashFunction)` is deprecated in modern Guava; switched to `Files.asByteSource(file).hash(...)`. Identical digest, confirmed by the passing ETag assertions. Build now emits **zero deprecation warnings**.  
- 🔍 **Compatibility verified, not assumed:** `HttpMethod` as a controller handler argument and `@RequestHeader(...) Optional<Date>` binding both still work on Spring 5.3 — and both are **removed in Spring 6**, which is why they pin this app to the javax line.  
  
### 📈 Build progression recorded in the log  
  
| Stage | Result |  
| --- | --- |  
| Baseline (pre-upgrade, Java 8 source) | ✅ `BUILD SUCCESS` — but **0 tests executed** |  
| OpenRewrite recipe pass | ✅ `BUILD SUCCESS` (32.6 s), 2 files changed |  
| First post-upgrade compile | ❌ `BUILD FAILURE` — 1 test-compile error |  
| After ETag filter fix | ✅ Compiles; ❌ 12 tests run, **11 failures** |  
| After Groovy fixture fix | ✅ `BUILD SUCCESS` — 12 tests, **0 failures** |  
| Final `mvn clean verify` | ✅ `BUILD SUCCESS` — jar built, class-file **major version 61** |  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### Reported by the tooling  
  
- 🏷️ OpenRewrite's headline figure: **`Estimate time saved: 40m`**.  
- 📊 The `SourcesFileResults` data table is more conservative: **5 scored transformations × 300 s = 25 minutes** (4 on `pom.xml`, 1 on `MainApplication.java`). The remaining 111 table rows carry `estimatedTimeSaving=0`.  
- ⚖️ Treat **25 minutes** as the defensible automated-recipe saving; the 40m headline is the plugin's own rounded estimate.  
  
### Estimated manual effort for the whole job  
  
| Work item | Est. manual effort |  
| --- | --- |  
| 🔢 Java 17 flip, compiler/plugin/property updates | 0.5 h |  
| 🏗️ Boot 1.2.3 → 2.7.18 + Spring 4.1.6 → 5.3.31; untangle 11 hand-pinned versions onto the BOM | 4 – 8 h |  
| 🧪 Groovy 2.4 → 3.0 / Spock 1.0 → 2.3 and wiring the never-built suite into Maven | 2 – 4 h |  
| 🐞 Spring 4.3 ETag filter API break | 0.5 h |  
| 🕵️ Diagnosing the Groovy `static final` compile-time inlining bug (obscure, 11 identical 404s, no stack trace) | 2 – 6 h |  
| 📚 Dependency hygiene, repo blocker, Guava deprecation, verification | 1 – 2 h |  
| **Total** | **≈ 10 – 21 engineer-hours (1.5 – 3 days)** |  
  
- 🚀 **Actual automated wall-clock: ~10.5 minutes end to end.**  
- 💰 **Net saving: roughly 1.5 – 3 engineer-days**, i.e. a **~60–120× compression** of elapsed time.  
- 🎁 **Unquantified bonus:** the recovered test suite. A manual upgrade would most likely have shipped green-but-unverified, since the specs were invisible to the build and the fixture bug only surfaces once they run.  
  
---  
  
## 6. ✅ Next Steps  
  
### Validation to perform before merge  
  
- 🚦 **Run the app.** The build and 12 specs pass, but no full application start-up or HTTP smoke test was performed (per execution policy). Start the service and exercise `GET`/`HEAD /download/{uuid}` and `/download/{uuid}/{filename}`, checking **ETag**, **If-None-Match → 304**, **If-Modified-Since**, **Content-Length** and **Content-Type** against the pre-upgrade behaviour.  
- 📊 **Verify the Actuator surface.** `spring-boot-starter-actuator` jumped 1.2.3 → 2.7.18, where endpoints moved under `/actuator` and are **secure-by-default**. Any existing monitoring or health-check probe URLs will need updating.  
- 🪵 **Check logging output.** Logback moved to 1.2.12 and `src/main/resources/logback.xml` nests an `<appender>` directly inside `<root>` instead of using `<appender-ref>`. Logback tolerates it, but confirm appenders still attach as intended.  
- 🔁 **Confirm reproducibility** of `mvn clean verify` on a cold local repository and in CI, since this run downloaded new artifacts from Maven Central.  
  
### Recommended improvements  
  
- 🧭 **Decide on the Spring Boot 3.x hop as a separate iteration.** Boot 2.7.18 is the correct javax + Java 17 landing spot but is **end-of-life** (OSS support ended Nov 2023). The hop requires a full `javax.*` → `jakarta.*` migration **plus** replacing two APIs removed in Spring 6 that `DownloadController` depends on: the `HttpMethod` handler-method argument and `Optional<Date>` `@RequestHeader` binding. Do not bundle this with the Java 17 work.  
- 🔐 **Scan the transitive stack.** Inherited from the 2.7.18 BOM and not reachable from this code, but worth a formal CVE review: `jackson-databind` 2.13.5, `snakeyaml` 1.30, `logback-classic` 1.2.12, `tomcat-embed-core` 9.0.83. These cannot be bumped far without leaving the javax line — treat them as a **driver for the Boot 3 decision** rather than patching in place.  
- ⚙️ **Set `springBootTargetVersion=2.7` for comparable modules.** This run used the `none` default, which left the framework bump entirely to the agent stage. Setting the target explicitly would let the toolkit's own `UpgradeSpringBoot_2_7` recipe and its Spring verification gate run, making the outcome auditable from the log rather than inferred from `dependency:tree`.  
- 🧪 **Protect the recovered test suite** with a CI assertion that test count > 0. The specs were silently dead for the project's entire history; a minimum-test-count gate prevents a regression to invisible coverage.  
- 🧹 **Minor cleanups:** `commons-codec` is declared but referenced by no source file; `FileSystemStorage` remains the placeholder its own Javadoc describes (returns `logback.xml` for every UUID — pre-existing, untouched); and no `spring-boot-maven-plugin` is declared, so `mvn package` yields a plain jar rather than an executable fat jar (matching the pre-upgrade build).

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 14 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 4.466912  
