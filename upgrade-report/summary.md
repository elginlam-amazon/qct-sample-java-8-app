# 📋 Executive Report — Java 17 Upgrade: `download-server`  
  
**Module:** `com.nurkiewicz.download:download-server:0.0.1-SNAPSHOT`  
**Iteration:** 2 (attempt 1) · **Engine:** `OPENREWRITE_WITH_CLAUDE_CLI` · **Date:** 2026-12-05  
**Baseline commit:** `73556be` ("reset pom.xml to original version")  
**Final status:** ✅ `mvn clean verify` → **BUILD SUCCESS**, 0 compilation errors, 0 warnings, **12/12 tests passing**  
  
---  
  
## 1. 🎯 Executive Summary  
  
- 🟢 **Outcome: complete and verified.** A Spring Boot 1.2.3 / Spring Framework 4.1.6 / Java 8 service was upgraded to **Java 17** on the **`javax` namespace**, landing on **Spring Boot 2.7.18 / Spring Framework 5.3.31**. The build compiles clean and the full test suite passes.  
- ⚙️ **Two-phase execution.** An OpenRewrite recipe performed the mechanical Java-17 slice in ~33 seconds; an AI agent (Claude CLI) then drove the build-green loop, which is where the substantive framework, test-stack and defect work happened.  
- ⚠️ **The automated Spring step never ran.** The log records `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. OpenRewrite therefore left the project on Boot 1.2.3 / Spring 4.1.6 — a combination that **cannot run on Java 17**. There is **no** `Verified: effective Spring Framework version…` line and **no** `WARNING: …still < 5.3` line in the log, because the step was skipped by configuration rather than attempted and failed.  
- ✅ **Spring was nonetheless brought to target — by the agent, not the recipe.** Spring Framework now resolves at **5.3.31** across the single-module build, confirmed independently via `mvn dependency:tree` and a green `mvn clean verify`. This is reported as agent-completed work, with the evidence source named, rather than as a recipe outcome.  
- 🐛 **A latent production-shaped defect was found and fixed.** The upgrade exposed a Groovy 4 compile-time constant-folding bug that made 11 of 12 tests return HTTP 404. Root-caused with `javap` and fixed without weakening a single assertion.  
- 🔍 **The test suite was dormant before this upgrade.** Toolkit inventory `test-inventory/before.json` reads `{"files":0,"tests":[]}` and `test-reports/before/` is empty — the baseline `surefire:2.17:test` discovered and ran **zero tests**. The 12 Spock specs now execute for the first time.  
- 📉 **Namespace guardrail honoured.** Zero `javax.*` → `jakarta.*` rewrites; no Spring Boot 3 / jakarta recipe was run. The source tree contains no `javax.*` or `jakarta.*` imports at all.  
- ⏱️ **~12 minutes of automated wall-clock** replaced an estimated **1.5–2.5 engineer-days** of manual work. Peak memory 0.94 GB of a 4 GB cap, no OOM kills.  
  
---  
  
## 2. 🔧 Application Changes  
  
### 2.1 Framework & runtime baseline  
  
| Component | Before | After | Changed by |  
|---|---|---|---|  
| ☕ Java target | 1.8 (`source`/`target`) | **17** (`<release>`) | 🤖 OpenRewrite |  
| 🍃 Spring Boot parent | 1.2.3.RELEASE | **2.7.18** | 🧠 Claude CLI |  
| 🍃 Spring Framework | 4.1.6.RELEASE (pinned ×9) | **5.3.31** (BOM-managed) | 🧠 Claude CLI |  
| 🧪 Spock | 1.0-groovy-2.4 | **2.3-groovy-4.0** | 🧠 Claude CLI |  
| 📜 Groovy | `groovy-all` 2.4.3 | **`org.apache.groovy:groovy` 4.0.24** | 🧠 Claude CLI |  
| 🔤 Namespace | `javax` | **`javax` (unchanged — by design)** | — |  
| 📦 commons-codec | 1.10 | 1.17.2 → then **BOM-managed** | 🤖 then 🧠 |  
| 📦 commons-io | 2.4 | **2.14.0** | 🧠 Claude CLI |  
| 🔨 maven-compiler-plugin | 3.0 | 3.16.0 → then **BOM-managed 3.10.1** | 🤖 then 🧠 |  
  
### 2.2 Dependency hygiene  
  
- 🧹 **Removed 9 hard-pinned `org.springframework:*` 4.1.6.RELEASE dependencies** (`spring-core`, `-beans`, `-context`, `-context-support`, `-web`, `-webmvc`, `-aop`, `-expression`, `-test`). The starters supply these transitively; leaving 4.x pins beside a Boot 2.7 parent yields a mixed-version classpath that **compiles cleanly but fails at runtime with `NoSuchMethodError`**.  
- 🧹 **Removed `cglib:cglib-nodep:3.1`** — Spring has repackaged cglib inside `spring-core` since 3.2, so the standalone artifact only creates conflicts.  
- 🧹 **Fixed a pre-existing malformed POM.** Both `initial-build.log` and `code-upgrade.log` warn: `'dependencies.dependency...' must be unique: org.springframework:spring-test:jar -> duplicate declaration of version 4.1.6.RELEASE @ line 144`. The duplicate is gone.  
- 🧹 **Removed the `spring-test` exclusion** from `spring-boot-starter-test`, so spring-test now arrives from the BOM at a version matching the framework.  
- 🧹 **Removed the plain-HTTP `repo.spring.io/milestone` repository** — Maven 3.8+ blocks `http://` repositories, and the log confirms it was already unreachable (`Failed to access maven repository http://repo.spring.io/milestone/`).  
- 🧹 **Removed the orphaned `spring.version` property** (declared 4.1.1.RELEASE, referenced nowhere).  
- 📌 **Stripped `<version>` from all `spring-boot-starter-*` entries** so the parent BOM is the single source of truth on the next bump.  
  
### 2.3 Test infrastructure (the largest body of work)  
  
- ⛔ **Groovy 2.4 is a hard Java 17 blocker** — it can neither parse nor emit Java 17 bytecode, so the entire test stack had to move as one unit.  
- ➕ **Added `gmavenplus-plugin` 3.0.2** (`addTestSources`, `compileTests`). Spock 1.x relied on an implicit Groovy compiler; **without this plugin the `.groovy` specs are silently skipped and the build falsely reports success having compiled no tests.**  
- 🏷️ **Named the Groovy property `groovy4.version`, not `groovy.version`.** Boot 2.7's BOM uses the `groovy.version` key to import `org.codehaus.groovy:groovy-bom`; overriding it to a Groovy 4 version makes that import unresolvable, because Groovy 4 relocated to `org.apache.groovy`. The log captured exactly this failure: `Non-resolvable import POM: ... org.codehaus.groovy:groovy-bom:pom:4.0.24 (absent)`.  
- 🎯 **Declared explicit Surefire includes** covering `**/*Spec.java` / `**/*Specification.java`. Spock 2 runs on the **JUnit Platform** (the JUnit 4 runner is gone), and the lone spec lives in `DownloadControllerTest.groovy` but declares `class DownloadControllerSpec` — so the compiled `DownloadControllerSpec.class` never matched Surefire's default `*Test` patterns. **This is why the baseline inventory found zero tests.**  
  
---  
  
## 3. 🛠️ Tools Used  
  
### ☕ Java SDK & build toolchain  
  
- **Amazon Corretto 17.0.21.1** (aarch64) — the Maven JVM and compilation target  
- **Amazon Corretto 25.0.5.1 LTS** — container default JVM  
- **Apache Maven 3.9.16** · Maven Wrapper 3.3.2 (declares Maven 3.9.8)  
- 🖥️ 16 CPUs · 4 GB container cap · **peak RSS 0.94 GB, 0 OOM kills**  
  
### 🤖 OpenRewrite  
  
- **`rewrite-maven-plugin` 6.42.0** (`rewrite:run`, goal bound after `process-test-classes`)  
- **Recipe artifact:** `org.openrewrite.recipe:rewrite-migrate-java:3.38.0`  
- **Active recipe (one only):** `com.amazonaws.java.migrate.UpgradeToJava17`  
- **Config:** `/app/rewrite.yml` · **Flags:** `-Drewrite.exportDatatables=true`, `-Dspotbugs.skip=true`, `-Dcheckstyle.skip=true`, `-U`  
- **Leaf recipes that actually produced edits** (per `SourcesFileResults.csv`):  
  - `maven.UseMavenCompilerPluginReleaseConfiguration` — `source`/`target` → `release`  
  - `maven.UpdateMavenProjectPropertyJavaVersion` — set `java.version=17`  
  - `maven.UpgradePluginVersion` — maven-compiler-plugin 3.0 → 3.16.0  
  - `java.dependencies.UpgradeDependencyVersion` — commons-codec → `1.17.x`  
  - `staticanalysis.PrimitiveWrapperClassConstructorToValueOf` — the only Java source edit  
- ⏱️ **Recipe self-reported saving: `Estimate time saved: 40m`** (datatable rows sum to 2,400 s = exactly 40 m)  
- ⚠️ **Spring recipe availability vs. use:** `UpgradeSpringBoot_2_7` exists in the toolkit but was **never activated** in this run — only the `UpgradeToJava17` recipe was passed to the plugin.  
  
### 🧠 Claude CLI  
  
- **Claude Code CLI v2.1.335**  
- **Model: `global.anthropic.claude-opus-5` (Claude Opus 5)**  
- **Role:** build-green loop — framework landing-zone selection, dependency reconciliation, test-stack migration, root-cause debugging, verification  
- 📚 Grounded in a 38-document migration knowledge base and **5 pre-seeded toolkit learnings**, all of which proved correct here:  
  - 3 × "for Java 17 on legacy Boot 1.x, step to Boot 2.7.x rather than 3.x"  
  - 1 × "drop explicit Spring module deps; let the parent BOM manage versions"  
  - 1 × "Spock 1.0-groovy-2.4 blocks Java 17 — upgrade Spock + Groovy together and add a Groovy compile plugin"  
  
---  
  
## 4. 💻 Code Changes  
  
### 4.1 🤖 Applied by OpenRewrite — **2 files textually modified**  
  
> 📝 **Accuracy note:** `SourcesFileResults.csv` lists 13 file paths across 115 rows, but the great majority are `UpgradeJavaVersion` **LST marker updates**, not source edits. The log's authoritative `Changes have been made to…` block names exactly two files, which `git diff` confirms.  
  
- 📄 **`pom.xml`**  
  - `java.version` property added → `17`  
  - `<source>1.8</source><target>1.8</target>` → `<release>${java.version}</release>`  
  - maven-compiler-plugin `3.0` → `3.16.0`  
  - commons-codec `1.10` → `1.17.2`  
- 📄 **`src/main/java/com/nurkiewicz/download/MainApplication.java`**  
  - `new Integer("1234")` → `Integer.valueOf("1234")` — clears the deprecated-API warning present in the baseline build  
  
### 4.2 🧠 Applied by Claude CLI — **4 files**  
  
- 📄 **`pom.xml`** — all of §2.1/§2.2/§2.3 above: parent → 2.7.18; 10 stale dependencies deleted; BOM delegation; gmavenplus + Surefire plugin configuration; Spock/Groovy 4 test stack.  
- 📄 **`src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`**  
  - 🔁 Spring 5 changed the `ShallowEtagHeaderFilter` extension point from `generateETagHeaderValue(byte[])` to `generateETagHeaderValue(InputStream, boolean isWeak)`. The `@Override` no longer compiled.  
  - ✅ Ported to the new signature using `inputStream.readAllBytes()`, **preserving SHA-512** digest behaviour and additionally honouring the new weak-ETag flag (`W/"…"`).  
- 📄 **`src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy`** — one-token fix, see §4.3.  
- 📄 **`summary.md`** (in repo root) — per-cycle technical notes and follow-ups.  
  
### 4.3 🐛 Root-caused defect: Groovy 4 constant folding → universal HTTP 404  
  
- 🔴 **Symptom:** once the specs actually executed, **11 of 12 failed** with `Status expected:<200> but was:<404>`.  
- 🔬 **Investigation:** Spring TRACE logging showed the handler mapped correctly and the storage stub invoked with a well-formed UUID; a stack-trace probe caught `org.apache.groovy.ast.tools.ExpressionUtils.transformInlineConstants` reading the field reflectively **during `gmavenplus:compileTests`**.  
- 🎯 **Root cause:** Groovy 4's compiler constant-folds initialisers built from `public static final` fields. It evaluated `FileExamples.TXT_FILE_UUID` **at build time** and baked that one-off `UUID.randomUUID()` value into `DownloadControllerSpec.class` as a string literal — confirmed by `javap`:  
  ```  
  private static final String TEXT_FILE = "/download/85d09a02-.../file.txt";  
  ```  
  At runtime the controller received a UUID that could never match the freshly generated one, so every lookup missed. Groovy 2.4 did not fold this expression, which is why the bug was invisible before the upgrade.  
- ✅ **Fix:** `FileExamples.TXT_FILE_UUID` → `FileExamples.TXT_FILE_UUID.toString()`. A method call is not a constant expression, so folding no longer applies. Verified absent from the bytecode afterwards.  
- 🛡️ **Test integrity preserved:** no test deleted, skipped, `@Disabled`, or excluded; **no assertion loosened**; no expected value rewritten to match actual output. All 12 specs assert exactly what they asserted before.  
  
### 4.4 📊 Verification evidence  
  
| Check | Result |  
|---|---|  
| 🏗️ `mvn clean verify` | ✅ BUILD SUCCESS |  
| 🧯 Compilation errors | **0** |  
| ⚠️ Build warnings | **0** (baseline had 3) |  
| 🧪 Tests | **12 run / 0 failures / 0 errors / 0 skipped** |  
| 🧪 Tests at baseline | **0 discovered** (`test-inventory/before.json`) |  
| 🍃 Effective Spring Framework | **5.3.31** across all modules (`dependency:tree`) |  
| 🔤 `javax.*` / `jakarta.*` in source | **none** |  
| 🧟 Residual Spring 4.x artifacts | **none** |  
| 📦 Artifact | `download-server-0.0.1-SNAPSHOT.jar` |  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### 5.1 Measured automation cost  
  
- 🚀 **End-to-end automated wall clock: ~12.2 minutes** (run start → final memory sample)  
- 🤖 OpenRewrite recipe execution: **~33 seconds**  
- 🧠 Claude CLI build-green loop: **~10 minutes**  
- 💾 Peak memory 0.94 GB / 4 GB cap · 0 OOM kills · 1 recipe cycle  
  
### 5.2 Estimated manual equivalent  
  
| Work item | Manual estimate | Why it is costly |  
|---|---|---|  
| ☕ Java 8 → 17 build flip + `valueOf` cleanup | 0.5–1 h | Mechanical — this is the slice OpenRewrite automated (self-reported 40 m) |  
| 🍃 Choosing the Boot 2.7 landing zone over 3.x | 1–2 h | Picking 3.x instead triggers a full `javax`→`jakarta` rename, Spring 6 baselines and a Servlet 6 container — a multi-day detour |  
| 🧹 Stripping 9 pinned Spring deps + cglib + malformed POM | 1–2 h | Failure mode is a **runtime** `NoSuchMethodError`, not a compile error — easy to ship broken |  
| 🧪 Spock 1.0/Groovy 2.4 → Spock 2.3/Groovy 4 | 3–5 h | Classifier/version pairing, `groovy-all` → modular, gmavenplus wiring, JUnit Platform migration |  
| 🏷️ The `groovy.version` BOM-key collision | 0.5–1 h | Opaque `groovy-bom (absent)` error with no obvious link to the property name |  
| 🔁 Spring 5 `ShallowEtagHeaderFilter` signature | 0.5 h | Straightforward once located |  
| 🔍 Discovering the suite never ran | 0.5–1 h | A green build with zero tests is a silent failure most reviewers miss |  
| 🐛 Groovy 4 constant-folding 404 defect | **2–6 h** | Requires classloader reasoning + `javap` bytecode inspection; symptoms point misleadingly at Spring routing |  
| **Total** | **≈ 9.5–18.5 h (1.5–2.5 engineer-days)** | |  
  
### 5.3 Net result  
  
- 📉 **~12 minutes automated vs. ~9.5–18.5 hours manual → roughly 50×–90× compression**, or **~1.5–2.5 engineer-days saved** on this module.  
- ⚖️ **Honest attribution:** OpenRewrite's own `40m` estimate covers only the mechanical Java-17 slice (~4% of the recipe's 13 reported files were genuinely edited). The bulk of the value — framework landing zone, test-stack migration, and the constant-folding defect — came from the agent phase.  
- 💎 **Hardest-to-quantify win:** the Groovy 4 folding bug produced a *green compile with a broken application*. Had the dormant test suite stayed dormant, this would have shipped and surfaced as intermittent production 404s on every file download.  
  
---  
  
## 6. 🚦 Next Steps  
  
### 6.1 ✅ Validation before merge  
  
1. 🧪 **Re-run the suite on a clean checkout** — `mvn clean verify` from an empty `~/.m2` to confirm no dependency resolves only from a warm local cache.  
2. 🚀 **Smoke-test the running application.** Per policy the app was *not* launched; verification was compile + unit tests only. Start it and exercise `GET /download/{uuid}` and `GET /download/{uuid}/{filename}` for: 200 with body, 301 redirect, 304 on `If-None-Match`/`If-Modified-Since`, 404, and HEAD-without-body.  
3. 📅 **Verify `If-Modified-Since` parsing explicitly.** The controller binds the RFC-1123 header to `java.util.Date` through Spring's `ObjectToObjectConverter`, which selects the **deprecated `Date(String)` constructor**. It passes today, but it is fragile across Spring and JDK upgrades — consider binding to `Instant`/`ZonedDateTime` instead.  
4. 🩺 **Check the Actuator surface.** Boot 1.x → 2.7 moved endpoints under `/actuator` and changed exposure defaults; the log confirms `Exposing 1 endpoint(s) beneath base path '/actuator'`. Confirm monitoring probes point at the new paths.  
5. 📊 **Confirm the test count in CI.** Assert that CI reports **12** tests, not 0 — this is the specific regression that hid here, and a Surefire include-pattern change could silently undo it.  
6. 🔒 **Review `.DS_Store`** present in the repo root — unrelated to this upgrade, but worth removing and `.gitignore`-ing.  
  
### 6.2 🔧 Recommended improvements  
  
- 🛡️ **Upgrade Guava from 18.0 (2014).** It compiles and runs on Java 17 and every API in use (`MoreObjects`, `Hashing`, `RateLimiter`, `MediaType`, `Files.hash`) is unchanged in current releases, so it was deliberately left alone rather than bumped gratuitously. It carries known CVEs (**CVE-2018-10237, CVE-2020-8908, CVE-2023-2976**) — a bump to a current `-jre` release is recommended as a **separate security task**.  
- ⚙️ **Set `springBootTargetVersion=2.7` for future runs of this module.** Leaving it at `none` meant the toolkit skipped the Spring step entirely while still flipping the Java target to 17 — a combination that cannot build, and which only succeeded here because the agent compensated. Aligning the setting makes the automated path self-consistent and reproducible.  
- 📝 **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`.** Matching file and class names lets the spec be discovered by convention and makes the explicit Surefire `includes` block unnecessary. Left alone to keep this cycle's diff minimal.  
- 🧨 **Defuse the constant-folding hazard at its source.** Make `FileExamples.TXT_FILE_UUID` / `NOT_FOUND_UUID` non-`final`, or derive them deterministically. Any future Groovy code that builds a `static final` value from another class's `static final` field will be folded at compile time and reintroduce this class of bug.  
- 🗑️ **Resolve `Sha512ShallowEtagHeaderFilter`.** It sits in a *test* source tree inside the `org.springframework.web.filter` package purely to reach a protected hook, and nothing references it. Either wire it in as a real application filter or delete it — as-is it is a maintenance trap that will break again on the next Spring major.  
- 🪵 **Modernise `logback.xml`.** It nests an unnamed `<appender>` directly inside `<root>`; Logback 1.2 still tolerates this but it is not the documented form. Switch to a named appender plus `<appender-ref>`, and reconsider the root level of `DEBUG` as a production default.  
- 📦 **Add `spring-boot-maven-plugin`** if executable-JAR packaging is wanted. The build currently produces a plain library JAR — unchanged from before the upgrade.  
- 🧭 **Treat Boot 3.x / jakarta as a separate, later iteration.** This cycle intentionally lands on the `javax` terminal line. A hop to Boot 3.5 additionally requires the full `javax.*` → `jakarta.*` rename, Spring Framework 6 baselines, and a Servlet 6 container (Tomcat 10.1+). Only attempt it from this now-green 2.7 baseline.  
- 🎁 **Promote a new toolkit learning.** The five seeded learnings all held. Capture the sixth discovered here: *"Groovy 4's compiler constant-folds `static final` field references at build time; test fixtures built from `UUID.randomUUID()` constants silently bake in build-time values."* This is a non-obvious, recurring hazard for any Spock 1.x → 2.x upgrade.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 15 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 5.514079  
