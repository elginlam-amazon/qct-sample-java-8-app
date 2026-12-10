# ☕ Java 17 Upgrade — Executive Report  
  
**Project:** `com.nurkiewicz.download:download-server` · **Iteration:** 6 · **Date:** 2026-12-10  
**Final build status:** ✅ `BUILD SUCCESS` — 0 compilation errors, 0 warnings, 0 deprecations, 12/12 tests passing  
  
---  
  
## 1. 📋 Executive Summary  
  
- 🎯 This cycle took a legacy Spring Boot 1.2.3 / Spring 4.1.6 file-download service to **Java 17** and landed it on the **javax-terminal Spring Boot 2.7.18 / Spring Framework 5.3.31** line, finishing with a fully green `mvn clean verify`.  
- ⚙️ The work split into two very unequal halves: the **automated OpenRewrite pass made textual changes to only 2 files** (`pom.xml` and one Java class, self-reported saving 40 minutes), while **everything else was completed by the Claude CLI agent** — the framework migration, the Groovy/Spock toolchain modernisation, and the build-breaking fixes.  
- ⚠️ **The automated Spring upgrade did not run at all.** The log states plainly: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. No `UpgradeSpringBoot_2_7` recipe executed, and **no `Verified: effective Spring Framework version…` gate line exists in the log** — see §6 for the provenance caveat this creates.  
- 🧪 The single most valuable finding was not a compile error: the project's **only real test suite had never been compiled or executed**. The baseline POM had no Groovy compiler plugin, so a 12-case Spock specification was silently skipped while the build reported success. Wiring it up exposed a genuine latent defect that 11 of the 12 specs then caught.  
- 📦 Outcome: Java 17 bytecode (major version 61), a launchable Boot jar, a single BOM governing all `spring-*` versions, and the `javax.*` namespace fully preserved — with **zero business-logic changes**.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Framework & runtime  
- ⬆️ **Spring Boot parent 1.2.3.RELEASE → 2.7.18** — the last javax-based Boot line, chosen per knowledge-base doc 25 (Java 17 + javax → Boot 2.7 / Spring 5.3). Jumping to Boot 3.x was deliberately rejected: it would force a `javax.*` → `jakarta.*` rewrite in the same change.  
- 🧹 **Removed all nine hand-pinned `spring-*` 4.1.6.RELEASE dependencies** (`core`, `beans`, `context`, `context-support`, `web`, `webmvc`, `aop`, `expression`, `test`) plus pinned starter versions, so the parent BOM is the single source of truth. Leftover pins are the classic cause of mixed Spring 4/5 classpaths that compile but fail at runtime with `NoSuchMethodError`.  
- 🗑️ **Dropped `cglib:cglib-nodep:3.1`** — Spring 5 bundles repackaged CGLIB; the standalone artifact only creates conflicts.  
- 🔒 **Removed the `http://repo.spring.io/milestone/` repository** — plaintext HTTP (and the log shows it failing to resolve anyway: `Failed to access maven repository http://repo.spring.io/milestone/`).  
- 🩹 **Fixed a pre-existing malformed POM** — the baseline declared `spring-test:4.1.6.RELEASE` twice, which Maven flagged as threatening build stability.  
  
### Test toolchain (previously non-functional)  
- 🧬 **Spock 1.0-groovy-2.4 → 2.3-groovy-3.0** and **Groovy 2.4.3 → 3.0.19** (BOM-managed). Groovy 2.4 can neither compile nor run on Java 17.  
- 🔌 **Added `gmavenplus-plugin` 3.0.2** (`addTestSources` + `compileTests`) — the missing piece that made `src/test/groovy` compile for the first time.  
- 🎯 **Added Surefire `<includes>` for `**/*Spec.java`** — required because the spec file is named `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`, which Surefire's defaults never match.  
- 📦 **Added `spring-boot-maven-plugin`** so the artifact is now a launchable Boot jar (`Start-Class: com.nurkiewicz.download.MainApplication`, 42 nested libraries).  
  
### Libraries  
- 🔼 Guava 18.0 → **32.1.3-jre** · commons-io 2.4 → **2.16.1** · commons-codec 1.10 → **1.17.2** (the last applied by OpenRewrite).  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version / Detail | Role in this cycle |  
| --- | --- | --- |  
| ☕ **Java SDK** | **Amazon Corretto 17.0.21.1** (`/usr/lib/jvm/java-17-amazon-corretto`) | Target & build JVM; output verified at **class-file major version 61** |  
| 🔨 **Apache Maven** | **3.9.16** | Build, test and packaging driver |  
| 🤖 **OpenRewrite** | **`rewrite-maven-plugin` 6.42.0** · recipe `com.amazonaws.java.migrate.UpgradeToJava17` | Automated Java-17 pass; **2 files textually changed**; self-reported saving **40m** |  
| 🧠 **Claude CLI** | **2.1.335 (Claude Code)** · model **`global.anthropic.claude-opus-5` (Claude Opus 5)** | Framework migration, build-fix loop, root-cause diagnosis, verification |  
| 📚 **Migration knowledge base** | 38 domain docs (doc 25 used for version targeting) | Selected the javax-safe Boot 2.7 / Spring 5.3 target |  
| 🚫 **Spring Boot recipe** | `UpgradeSpringBoot_2_7` — **never executed** | Skipped: `springBootTargetVersion=none` |  
  
### 🤖 OpenRewrite — what it actually applied  
- ✏️ `pom.xml`: `UseMavenCompilerPluginReleaseConfiguration` (added `<release>17</release>`), `UpdateMavenProjectPropertyJavaVersion` (`java.version` → 17), `UpgradePluginVersion` (maven-compiler-plugin 3.0 → 3.16.0), `UpgradeDependencyVersion` (commons-codec 1.10 → 1.17.x).  
- ✏️ `MainApplication.java`: `PrimitiveWrapperClassConstructorToValueOf` — the **only** source-code transform it made.  
- 📊 Data tables: `SourcesFileResults.csv` records 115 rows across 13 source paths, but the vast majority are Java-version *metadata* rows from the `UpgradeJavaVersion` family. Only the two files above were textually modified (independently confirmed by `git status`).  
- ❌ **No Spring, javax→jakarta, Hibernate, or JUnit-migration recipe appears anywhere in the data tables.**  
  
---  
  
## 4. 💻 Code Changes  
  
Four files changed in total — **two by OpenRewrite, two by the agent.** No business logic was altered.  
  
- 🤖 **`pom.xml`** *(OpenRewrite, then substantially rewritten by the agent)* — Java 17 compiler config and commons-codec bump from the recipe; the Boot 2.7.18 parent, dependency de-pinning, Groovy/Spock modernisation and plugin wiring from the agent.  
- 🤖 **`MainApplication.java`** *(OpenRewrite)* — `new Integer("1234")` → `Integer.valueOf("1234")`; clears a deprecation warning present in the baseline build.  
- 🧠 **`Sha512ShallowEtagHeaderFilter.java`** *(agent — the only genuine compilation error)* — `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])` does not exist in Spring 5.3. The real signature was confirmed with `javap` against the resolved jar rather than guessed: `generateETagHeaderValue(InputStream, boolean isWeak) throws IOException`. The override was adapted, preserving SHA-512 hashing and the quoted-hash format, and honouring the new weak-ETag (`W/`) flag.  
- 🧠 **`FileExamples.java`** *(agent — test fixture)* — `UUID.randomUUID()` → fixed `UUID.fromString(...)`, with an in-file comment explaining why.  
- 🧠 **`FileSystemPointer.java`** *(agent)* — `Files.hash(target, …)` → `Files.asByteSource(target).hash(…)`, removing the last deprecation warning. Behaviour-identical and covered by the spec asserting the exact SHA-512 hex of `download.txt`.  
  
### 🐛 Root-cause highlight: the 404 that 11 specs caught  
- 🔍 Once the Spock suite actually ran, 11 of 12 specs failed with a uniform **404**. Diagnosis was proven from the compiled constant pool, not assumed:  
  ```  
  private static final String TEXT_FILE = "/download/8d386b9e-…-5f5ec2f85e22/file.txt";  
  ```  
- 🧬 The Groovy compiler loads `FileExamples`, executes its static initializer **at compile time**, and constant-folds the concatenation into a String literal — baking in the *compiler's* random UUID, which can never match the one generated at test runtime. `FileStorageStub` therefore always returned `Optional.empty()`.  
- ✅ Fixing the fixture to stable UUIDs made all 12 specs pass **on their original assertions**. No test was deleted, disabled, skipped or weakened, and the spec file itself was not modified.  
  
### ✅ Verification performed  
- `mvn clean verify -Dmaven.compiler.showDeprecation=true` → BUILD SUCCESS, **0 errors / 0 warnings / 0 deprecations**, `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`.  
- `mvn dependency:tree` → Boot 2.7.18 and Spring 5.3.31 uniform; no Spring 4.x, no `cglib-nodep`.  
- Namespace guardrail → **zero `jakarta.*` imports**; `tomcat-embed-core:9.0.83` confirms the `javax.servlet` line.  
- Actuator surface → test log shows `Exposing 1 endpoint(s) beneath base path '/actuator'`.  
- Per instructions, the application jar was **not** executed.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### Measured  
- 🤖 **OpenRewrite self-reported: 40 minutes** (`Estimate time saved: 40m`; the `SourcesFileResults` table sums to exactly 2400 s). Recipe wall-clock: **32 seconds**.  
- 🧠 **Claude CLI agent: ~21 minutes** of wall-clock across 3 turns, at a session cost of **$4.24**.  
- ⏲️ **Total automated cycle: well under 30 minutes.**  
  
### Manual-equivalent estimate *(informed judgement, not measured)*  
| Task | Est. manual effort |  
| --- | --- |  
| Boot 1.2.3 → 2.7.18 parent migration + de-pinning 9 Spring artifacts | 3–5 h |  
| Groovy 2.4 → 3.0 / Spock 1.0 → 2.3 toolchain modernisation + discovering tests never compiled | 3–4 h |  
| Diagnosing the Groovy compile-time constant-folding 404 | 4–8 h |  
| Spring 5.3 `ShallowEtagHeaderFilter` API change | ~0.5 h |  
| Guava deprecation + dependency/namespace auditing | 1–2 h |  
| **Total** | **≈ 12–20 engineer-hours (1.5–2.5 engineer-days)** |  
  
- 📉 **Net effect: roughly 1.5–2.5 engineer-days compressed into under half an hour (~25–40× speed-up).**  
- 💡 Note the asymmetry: OpenRewrite's 40-minute credit covers only mechanical Java-17 syntax and version bumps. The majority of the saving came from the agent-driven framework migration and especially the constant-folding diagnosis — a failure mode that routinely consumes a full day of manual debugging because the symptom (a uniform 404) points nowhere near the cause (a compile-time optimisation in a test fixture).  
  
---  
  
## 6. 🚀 Next Steps  
  
### 🔐 Critical — Spring upgrade provenance (read first)  
- ⚠️ **The automated Spring upgrade was never applied.** The log shows `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`, confirmed by the environment (`SPRING_BOOT_TARGET_VERSION=none`). Consequently **no `Verified: effective Spring Framework version…` line and no `WARNING: …still < 5.3` line exist in the log** — the verification gate never activated, and no Spring recipe appears in the OpenRewrite data tables.  
- 📌 **Status to record: the Spring result is applied-but-not-pipeline-verified.** The final state *does* resolve to Boot 2.7.18 / Spring Framework 5.3.31 uniformly across all nine `spring-*` artifacts — but that was achieved by **hand-editing in the agent**, evidenced only by `mvn dependency:tree` and a green `mvn clean verify`. **No pipeline assertion and no recipe backs it.** Treat it as requiring reviewer confirmation, not as a gate-verified upgrade.  
- ▶️ **Action: re-run with `springBootTargetVersion=2.7`.** This is the single highest-value fix and it is **pipeline configuration, not code** — unfixable from inside the repository. Until it is set, every iteration restarts from Boot 1.2.3 (now the 3rd cycle running) and the Spring outcome keeps resting on agent-run dependency resolution.  
- ▶️ **Action: set `ENABLE_RUNTIME_VALIDATION=true`** — confirmed `UNSET` for a **4th consecutive iteration**, so the smoke-start gate never executed. The build now produces a launchable Boot jar, so the gate finally has something to start. *(Substitute evidence meanwhile: all 12 specs load the full `@SpringBootApplication` context, including auto-configuration and actuator.)*  
  
### 🔍 Validation before merge  
- 🌐 **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and `/download/{uuid}/{filename}`, plus `/actuator/health`. Specifically confirm throttled streaming (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) behaves under real Tomcat 9 rather than MockMvc. Not performable here — no deployed instance, and executing the jar is out of scope.  
- 📉 **Confirm the actuator surface with the service owner** — needs a human. Only `/actuator/health` is exposed now, versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`. Verified this cycle: no `application.properties`/`application.yml` exists and nothing in the tree references an actuator path (the only hit is the starter coordinate in `pom.xml`). **Decision taken:** keep Boot 2.7's secure-by-default exposure rather than re-opening `/env`, `/beans` and `/threaddump` on a guess. If something does depend on the old paths, re-expose explicitly via `management.endpoints.web.exposure.include` rather than reverting.  
- 🧬 **Review the fixed UUIDs in `FileExamples`** — correct and necessary, but a reviewer unfamiliar with Groovy's compile-time constant folding will read `UUID.fromString(...)` as an arbitrary change. The in-file comment explains why.  
- 🧪 **Review the newly-active test suite** — 12 specs are executing for the first time. Confirm the assertions reflect current expected behaviour, since they have never actually gated a build.  
  
### 🛠️ Improvement recommendations  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`** so the filename matches the class and the Surefire `<includes>` workaround becomes unnecessary. Deferred to avoid churn in a test file.  
- 🧱 **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing, flagged in its own javadoc) — replace with the real storage implementation before production use.  
- 🕰️ **`If-Modified-Since` precision.** The spec sends RFC-1123 (whole seconds) while `FileSystemPointer.modifiedAfter` compares a millisecond-precision timestamp, but the 304 is produced earlier by Spring's own `ServletWebRequest.checkNotModified` (second precision), making the app-level comparison effectively dead code on this path. Relatedly, binding the header to `Optional<Date>` relies on `ObjectToObjectConverter` finding the deprecated `new Date(String)` constructor — fine on Java 17, but `@DateTimeFormat` or an `Instant`-based signature would be more robust.  
- 🧩 **`spock-core` resolves `junit-platform-engine` to 1.8.2** (down from the 1.9.2 it declares) because the Boot 2.7.18 `junit-bom` wins. All 12 specs pass, so the BOM-consistent set is correct; if a future Spock feature misbehaves, pin `junit-jupiter.version` to 5.9.x rather than overriding individual `junit-platform-*` artifacts.  
- 🧷 **Groovy line is intentional:** Boot 2.7's BOM imports `org.codehaus.groovy:groovy-bom:${groovy.version}`, so moving to Groovy 4 (`org.apache.groovy`) makes that BOM import unresolvable. Stay on Groovy 3 until Boot 3.  
- 🚧 **Boot 3 / jakarta is a separate iteration.** This cycle deliberately lands on the javax-terminal 2.7 line. Do not start the jakarta move until this is merged and verified.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 18 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 6.309816  
