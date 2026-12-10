# 📊 Java Version Upgrade — Executive Report  
  
**Project:** `com.nurkiewicz.download:download-server` 0.0.1-SNAPSHOT (Spring Boot file-download service)  
**Iteration:** 4 (attempt 1) · **Engine:** `OPENREWRITE_WITH_CLAUDE_CLI` · **Start commit:** `73556be`  
**Target:** Java 17 · **Report date:** 2026-12-10  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **Outcome: successful.** The module builds and tests clean on **Java 17** — `mvn clean verify` ends in `BUILD SUCCESS` with **zero compilation errors, zero Maven warnings and zero deprecation warnings**, and produces an executable Spring Boot jar (`JarLauncher` + `BOOT-INF/`).  
- 🧪 **Test coverage went from nothing to real.** `test-inventory/before.json` recorded `{"files":0,"tests":[]}` — the pre-upgrade build reported `BUILD SUCCESS` while running **zero** tests. The suite now compiles and executes **12/12 Spock specs**, green across 7 consecutive runs.  
- ⚠️ **Honest split of credit: OpenRewrite did ~5% of the work, the AI agent did the rest.** The automated recipe pass touched **2 files** with **5 edits** (self-estimated 40 minutes saved). Everything structural — the framework hop, the test stack, the real defect — was completed by the Claude CLI agent across 3 invocations.  
- 🚨 **The OpenRewrite Spring step never ran.** The log states plainly: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. The only active recipe was `com.amazonaws.java.migrate.UpgradeToJava17`. **No Spring recipe executed and no Spring verification gate output exists in the log** (0 occurrences of `WARNING … still < 5.3`; the 2 hits for `Verified: effective Spring Framework version` are inside the agent's own summary text at log lines 2195/2270, *not* toolkit output).  
- ✅ **Spring nevertheless reached the target — agent-applied, agent-verified.** Spring Boot `1.2.3.RELEASE → 2.7.18`, effective **Spring Framework 5.3.31 (≥ 5.3 ✔)** across the module, confirmed by agent-run `dependency:tree` / `dependency:list` and a direct parse of the Boot BOM's 1156 managed entries. ⚠️ **This is agent-reported, not machine-gated** — the toolkit's verification gate was bypassed because the Spring step was skipped, so a reviewer should treat the Spring outcome as *verified by evidence in the transcript* rather than *certified by the pipeline*.  
- 🔒 **Namespace guardrail held.** Stayed entirely on `javax.*`; no `javax → jakarta` rewrite and no Spring Boot 3 recipe. Proven by inspection: the only `jakarta`-named jar on the runtime classpath ships **19 `javax/` entries and 0 `jakarta/` entries**.  
- 🐛 **One genuine latent defect found and fixed** that a version bump alone would have shipped broken — a Groovy 3 compile-time constant-inlining bug that made 11 of 12 specs return HTTP 404.  
  
---  
  
## 2. 🔧 Application Changes  
  
### 📦 Build & framework (`pom.xml`)  
  
- ⬆️ Parent `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18** — the only javax-preserving option for Java 17 (KB doc 25).  
- 🧹 **Deleted all 9 hand-pinned `spring-* 4.1.6.RELEASE` dependencies** (`core`, `beans`, `context`, `context-support`, `web`, `webmvc`, `aop`, `expression`, `test`) plus a **duplicate `spring-test`** declaration that was emitting a Maven *"must be unique"* model warning (visible in the log's first 10 lines). Leftover pins are the classic cause of a mixed Spring 4/5 classpath that compiles but fails at runtime with `NoSuchMethodError`.  
- 🧹 Removed `cglib:cglib-nodep:3.1` (Spring bundles repackaged CGLIB since 3.2), the unused `spring.version=4.1.1.RELEASE` property, and the plain-HTTP `repo.spring.io/milestone` repository — which the log shows was **unreachable anyway** (`Failed to access maven repository http://repo.spring.io/milestone/`).  
- 🔗 Stripped `<version>` from all `spring-boot-starter-*` entries so they inherit the parent BOM.  
- 📦 Added `spring-boot-maven-plugin` — the Boot 2.x parent does not auto-bind `repackage`, so without it `package` produced a plain, non-runnable jar.  
  
### 🧪 Groovy / Spock test stack — rebuilt as a unit (4 coupled changes)  
  
> Spock `1.0-groovy-2.4` cannot run on Java 17. This was **not** a version bump.  
  
- 1️⃣ Replaced monolithic compile-scoped `groovy-all:2.4.3` with modular **test-scoped `org.codehaus.groovy:groovy`**, BOM-managed → **3.0.19**, so Groovy can never drift from the parent.  
- 2️⃣ Added **`gmavenplus-plugin` 3.0.2** (`addTestSources` + `compileTests`) — previously *nothing* compiled `src/test/groovy`.  
- 3️⃣ Declared **`maven-surefire-plugin`** (inherited 2.22.2, JUnit-Platform capable) with `**/*Spec.java` in `<includes>` — the spec class is `DownloadControllerSpec`, which matches none of Surefire's defaults, so specs would compile and then silently not run.  
- 4️⃣ Hoisted Spock to a single `spock.version=2.3-groovy-3.0` property shared by `spock-core` + `spock-spring`.  
- 📈 **Result: 0 → 12 executing tests.**  
  
### 📚 Dependency hygiene (carry-over item from iteration 3, closed)  
  
- ⬆️ **Guava 18.0 (2014) → 33.4.8-jre** (KB doc 11: 31.0 minimum, 33.4.0 recommended for Java 17).  
- ⬆️ **commons-io 2.4 → 2.19.0**; only `FileUtils.ONE_MB` is used.  
- 🗑️ **Dropped `commons-codec` entirely** — confirmed never imported; now absent even transitively.  
  
---  
  
## 3. 🛠️ Tools Used  
  
### ☕ Java SDK  
  
- 🏗️ **Build toolchain:** Amazon Corretto **17.0.21.1** (`/usr/lib/jvm/java-17-amazon-corretto.aarch64`) running **Apache Maven 3.9.16**.  
- 📦 **Container default JDK:** Amazon Corretto **25.0.5.1** (LTS) on `PATH`; compilation pinned to `--release 17`.  
- 🖥️ **Environment:** aarch64 Linux, 16 CPUs, 4 GB container limit — peak usage **1.07 GB**, **0 OOM kills**.  
  
### 🔄 OpenRewrite  
  
- 🔌 **`rewrite-maven-plugin` 6.42.0**  
- 📜 **Active recipe (the only one):** `com.amazonaws.java.migrate.UpgradeToJava17`  
- 🧩 **Leaf recipes that produced edits** (from `SourcesFileResults`):  
  - `org.openrewrite.maven.UseMavenCompilerPluginReleaseConfiguration` ×1  
  - `org.openrewrite.maven.UpdateMavenProjectPropertyJavaVersion` ×3  
  - `org.openrewrite.maven.UpgradePluginVersion` ×2  
  - `org.openrewrite.java.dependencies.UpgradeDependencyVersion` ×1 *(commons-codec → 1.17.x)*  
  - `org.openrewrite.staticanalysis.PrimitiveWrapperClassConstructorToValueOf` ×1  
- 📊 **Data-table reading:** 115 result rows across 13 source paths — but **only 2 files received textual edits** (`pom.xml`, `MainApplication.java`, matching the plugin's own *"Changes have been made to"* output). The other **77 rows are `UpgradeJavaVersion` Java-version *marker* updates with `estimatedTimeSaving=0`**, not code changes.  
- ⏱️ **OpenRewrite self-estimate:** `Estimate time saved: 40m` · runtime 36 s  
- 🚫 **Spring step:** `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)` — **no** `UpgradeSpringBoot_2_7`, **no** verification gate.  
  
### 🤖 Claude CLI  
  
- 💻 **Claude CLI 2.1.335** (Claude Code)  
- 🧠 **Model: `global.anthropic.claude-opus-5` (Claude Opus 5)** — all 3 invocations  
- 🔁 **3 invocations · 76 agent turns · ~22.1 min wall-clock** (901 s + 344 s + 84 s) · **$6.58** cumulative  
- 📖 Consulted the migration knowledge base (docs 11, 14, 25) and **6 pre-applied toolkit learnings** on the Boot 1.x → 2.7 landing strategy and the Groovy/Spock rebuild.  
  
---  
  
## 4. 💻 Code Changes  
  
### 🤖 Applied by OpenRewrite (2 files)  
  
| File | Change |  
| --- | --- |  
| `pom.xml` | `java.version=17` added; `maven-compiler-plugin 3.0 → 3.16.0`; `<source>/<target> 1.8` → `<release>${java.version}`; `commons-codec 1.10 → 1.17.2` |  
| `MainApplication.java` | `new Integer("1234")` → `Integer.valueOf("1234")` |  
  
### 👤 Applied by the Claude CLI agent  
  
- 🔧 **`Sha512ShallowEtagHeaderFilter`** — Spring 5.3 removed `generateETagHeaderValue(byte[])`; the `@Override` no longer compiled. Re-implemented against `generateETagHeaderValue(InputStream, boolean isWeak)`, preserving SHA-512 and honouring the `isWeak` → `W/` prefix as Spring's own implementation does.  
- 🐛 **`FileExamples` — the real defect.** After the stack went green, **11 of 12 specs failed `expected:<200> but was:<404>`**. Root cause, confirmed from a `<clinit>` stack trace showing `org.apache.groovy.ast.tools.ExpressionUtils.transformInlineConstants`: the **Groovy 3 compiler constant-folds `static final` fields by reflectively initialising the owning class inside the compiler JVM**. So `TXT_FILE_UUID = UUID.randomUUID()` was evaluated at *compile* time and baked into the spec's bytecode as a literal, while `FileStorageStub` compared against a *different* UUID generated at *runtime* — the lookup missed and the controller correctly returned 404. Groovy 2.4 did not fold this expression.  
  - ✅ **Fix:** the two fixture UUIDs are now fixed literals, so compile-time and runtime values agree. **No assertion was relaxed, no test disabled, no test deleted** — `DownloadControllerTest.groovy` is byte-identical to `HEAD`.  
- ⚙️ **`FileSystemPointer`** — `Files.hash(File, HashFunction)` is deprecated for removal in modern Guava; switched to the documented replacement `Files.asByteSource(target).hash(Hashing.sha512())`.  
  - 🔐 **ETag verified byte-identical** against both the pre-upgrade Guava 18 output and an independent `sha512sum` (`0a50261e…01bf2425`). This mattered because the ETag is part of the HTTP caching contract and **no test would have caught a silent change** — both sides of the ETag assertion are computed by the same code.  
  - 🧪 The `Optional.transform`/`or` branch in `ExistingFile.toMediaType` is **not covered by any spec**, so it was exercised directly against the new jar (`text/plain` → no-charset branch; `text/plain; charset=utf-8` → `UTF-8`).  
- 🚫 **Business logic untouched.** The entire `src/main` diff is **two lines** (the `Files.hash` swap + OpenRewrite's `Integer.valueOf`). No control flow or behaviour changed.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### 📉 What the tooling self-reported  
  
- 🔄 **OpenRewrite: 40 minutes** (`Estimate time saved: 40m`) — covering only the 5 mechanical edits across 2 files.  
  
### 📊 Realistic manual-effort equivalent  
  
| Workstream | Manual estimate | Why |  
| --- | --- | --- |  
| 🏗️ Boot 1.2.3 → 2.7.18 POM surgery | 2–4 h | 9 pins + duplicate dep + BOM reconciliation; failure mode is runtime, not compile-time |  
| 🧪 Groovy/Spock stack rebuild | 3–6 h | 4 coupled changes; **noticing that 0 tests ran behind a green build is the hard part** |  
| 🔧 Spring 5.3 filter API break | 15–30 min | Straightforward signature change |  
| 🐛 Groovy 3 constant-inlining 404 bug | **4–8 h** | Presents as "11 tests fail with 404" with no obvious cause; requires knowing the compiler inlines constants |  
| 📚 Guava 18 → 33 + ETag/charset verification | 1–2 h | Deprecated API plus contract-level verification |  
| 🔍 Dependency audit, BOM + namespace proof | 1–2 h | BOM parse, tree audit, jar-level javax/jakarta inspection |  
| **Total** | **≈ 12–22 h (1.5–3 engineer-days)** | |  
  
- ⚡ **Automated elapsed time: ~23 minutes** (36 s OpenRewrite + ~22.1 min agent) at **$6.58** compute cost.  
- 📈 **Net saving ≈ 11.5–21.5 hours**, i.e. roughly a **30–60× compression** of elapsed time.  
- 💡 **Where the value actually came from:** OpenRewrite's 40-minute estimate understates the outcome by an order of magnitude. The dominant savings were the Groovy-3 inlining diagnosis and the discovery that the "passing" baseline ran no tests at all — neither is something a recipe pass detects.  
  
---  
  
## 6. 🚀 Next Steps  
  
### 🔍 Validation before merge  
  
- ▶️ **Set `ENABLE_RUNTIME_VALIDATION=true` and re-run.** Confirmed **unset for the second iteration running**, so the smoke-start gate never executed. It is a harness/toolkit environment variable, **not a repository setting**, so it cannot be fixed from inside the codebase. The build now produces an executable Boot jar, so the gate has something to launch. *(Substitute evidence today: all 12 specs load the full `@SpringBootApplication` context including auto-configuration and actuator.)*  
- 🔐 **Re-run with `springBootTargetVersion=2.7` to get the Spring outcome machine-checked.** This is the single highest-value configuration fix: it would run `UpgradeSpringBoot_2_7` automatically **and** activate the `Verified: effective Spring Framework version…` gate. Right now the Spring result (5.3.31) rests on agent-run dependency resolution rather than a pipeline assertion.  
- 🌐 **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and `/download/{uuid}/{filename}`, plus `/actuator/health`. Confirm throttled streaming (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) behaves under real Tomcat 9 rather than MockMvc.  
- 📉 **Confirm the actuator surface with the service owner.** Only `/actuator/health` is exposed now (log: *"Exposing 1 endpoint(s) beneath base path '/actuator'"*) versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`. If a dashboard or probe depended on the old paths, re-expose via `management.endpoints.web.exposure.include` rather than reverting.  
  
### 🛠️ Improvement recommendations  
  
- 🧱 **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing, flagged in its own javadoc) — replace with the real storage implementation before production use.  
- 🕐 **`If-Modified-Since` precision — investigated, *not* a flake.** The spec sends RFC-1123 (whole seconds) while `FileSystemPointer.modifiedAfter` compares a millisecond-precision timestamp, but the 304 is produced earlier by Spring's own `ServletWebRequest.checkNotModified` (second precision). Deterministic across 7 runs; the app-level comparison is effectively dead code on this path. Worth tidying for HTTP correctness, left alone as pre-existing behaviour.  
- 📌 **`spock-core` resolves `junit-platform-engine` to 1.8.2**, down from the 1.9.2 it declares, because the Boot 2.7.18 `junit-bom` wins. All 12 specs pass, so the BOM-consistent set is correct; if a future Spock feature misbehaves, pin `junit-jupiter.version` to 5.9.x rather than overriding individual `junit-platform-*` artifacts.  
- 📝 **Spec filename vs class name:** `DownloadControllerTest.groovy` contains `DownloadControllerSpec`. Legal Groovy, and the reason the Surefire `<includes>` entry is mandatory. Renaming to `DownloadControllerSpec.groovy` would let defaults work — deferred to avoid churn in a test file.  
- 🧭 **If a jakarta future is planned, keep this staging.** The module is now a clean **Boot 2.7 / Spring 5.3 javax baseline** — the correct launch point for a later, separately-validated Boot 3.x hop (`springBootTargetVersion=3.5`), which would force `javax.* → jakarta.*` plus Spring Security/Hibernate changes **and** require Spock ≥ 2.4 / Groovy 4.  
  
### 📌 Record correction  
  
- 🔢 Iteration 3's notes refer to *"the 16 specs"*. The actual count is **12** — corroborated independently by Surefire output and by `test-inventory/before.json`. The spec file is byte-identical to `HEAD`, so **no test was lost**; 16 was a miscount in the prior iteration's notes.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 27 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 9.412624  
