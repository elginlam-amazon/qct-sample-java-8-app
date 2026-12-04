# 📊 Java 17 Upgrade — Executive Report  
  
**Module:** `e2e-mx8dt52v5158-cc-java` · `com.nurkiewicz.download:download-server` (0.0.1-SNAPSHOT)  
**Repository:** `elginlam-amazon/qct-sample-java-8-app` · branch `e2e-mx8dt52v5158-java-upgrade-itr-2`  
**Iteration:** 2 · **Date:** 2026-12-04 · **Engine:** `OPENREWRITE_WITH_CLAUDE_CLI`  
**Configured target:** Java 17 · `springBootTargetVersion=none` · `jakartaEeTarget=none`  
  
---  
  
## 1. 📝 Executive Summary  
  
This iteration took a Spring Boot 1.2.3 / Java 8 file-download service to a **green Java 17 build with a fully executing test suite**. The automated OpenRewrite pass (recipe `com.amazonaws.java.migrate.UpgradeToJava17`) completed successfully but touched only **two files** — it flipped the build to Java 17 and modernised one deprecated constructor. It made **no Spring changes at all**, because the pipeline's Spring step was explicitly skipped by configuration (`springBootTargetVersion=none`). That left the project in a non-viable state: a Java 17 compiler target sitting on Spring Framework 4.1.6 and a Spock 1.0 / Groovy 2.4 test stack, neither of which can function on JDK 17. The Claude CLI build-fix phase closed that gap — stepping the Spring Boot parent to the javax-terminal 2.7.18 line, pruning eleven hand-pinned Spring 4.1.6 artifacts in favour of parent BOM management, and rebuilding the Groovy/Spock test toolchain. The final state is **`mvn clean verify` → BUILD SUCCESS, 12 tests run, 0 failures**, with the `javax.*` namespace fully preserved (no jakarta crossover). The headline qualitative win: the project's Spock specification **had never actually executed** — no Groovy compiler plugin was configured, so `src/test/groovy` was silently skipped and the pre-upgrade build reported zero tests. The upgrade turned 0 executing tests into 12 passing ones.  
  
- ✅ **Outcome: SUCCESS** — zero compilation errors, zero test failures, deployable jar produced  
- ⚠️ **Caveat:** the Spring modernisation was **agent-applied, not recipe-applied** — see §2 for the accuracy note  
- 🔒 **Namespace guardrail held** — `javax.*` throughout, Tomcat 9, no `jakarta.*` imports in any source file  
- 🧪 **Test coverage activated** — 0 → 12 executing tests (the specs were previously dead code)  
  
---  
  
## 2. 🔧 Application Changes  
  
### 2.1 ⚙️ Applied by OpenRewrite (verified from `SourcesFileResults` + "Changes have been made to" lines)  
  
Only **2 files were actually modified on disk**, despite 115 datatable rows across 13 source files. The remaining rows are `UpgradeJavaVersion` marker-propagation entries carrying `estimatedTimeSaving=0` — metadata stamping, not text edits.  
  
| File | Recipe | Change |  
|---|---|---|  
| 📄 `pom.xml` | `UpdateMavenProjectPropertyJavaVersion` | Added `<java.version>17</java.version>` |  
| 📄 `pom.xml` | `UseMavenCompilerPluginReleaseConfiguration` | `<source>1.8</source><target>1.8</target>` → `<release>${java.version}</release>` |  
| 📄 `pom.xml` | `UpgradePluginVersion` | `maven-compiler-plugin` 3.0 → 3.16.0 |  
| 📄 `pom.xml` | `UpgradeDependencyVersion` | `commons-codec` 1.10 → 1.17.2 |  
| ☕ `MainApplication.java` | `PrimitiveWrapperClassConstructorToValueOf` | `new Integer("1234")` → `Integer.valueOf("1234")` |  
  
- ✅ OpenRewrite phase: **BUILD SUCCESS** in 34.3s, self-reported *"Estimate time saved: 40m"*  
- ⚠️ Two repositories were unreachable during resolution: `http://repo.spring.io/milestone/` and `https://repository.apache.org/snapshots`  
  
### 2.2 🌱 Spring Upgrade — Accuracy Statement  
  
**The OpenRewrite Spring upgrade did not run.** The log states plainly:  
  
```  
========================================  
Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)  
========================================  
```  
  
- ❌ **No** `Verified: effective Spring Framework version ...` line exists in the log  
- ❌ **No** `WARNING (static): lowest effective Spring Framework version is ...` line exists either  
- 📌 Both are absent because the Spring step was skipped entirely — the static verification gate **never executed**. There is no pipeline-issued verdict on the Spring version for this run.  
- 📌 OpenRewrite's contribution to the Spring stack was therefore **zero**. After the recipe pass the POM still declared `spring-boot-starter-parent` **1.2.3.RELEASE** plus eleven hand-pinned `spring-*` **4.1.6.RELEASE** artifacts.  
  
**What the Spring stack actually ended up at, and on whose authority:** the move to Spring Boot 2.7.18 / **Spring Framework 5.3.31** was applied by the **Claude CLI build-fix phase**, and the only evidence of the effective version is a `mvn dependency:tree` run captured in the log (`spring-core`, `spring-web`, `spring-beans`, `spring-webmvc`, `spring-aop`, `spring-context`, `spring-expression`, `spring-jcl` all resolving to `5.3.31`). So the target **was** reached and is internally consistent — but it was reached by agent-authored POM edits and confirmed by dependency resolution, **not** by the recipe and **not** by the pipeline's verification gate. Treat this as the single item most worth a human eye.  
  
- 🚩 **Governance gap:** a Java 17 flip shipped against a configuration that asked for no Spring change. Per the toolkit's own compatibility matrix (KB doc 25), Java 17 on the javax track *requires* Boot 2.7 / Spring 5.3 — Spring 4.1 compiles but fails at context startup, since its bundled CGLIB/ASM cannot read class-file v61. The configuration and the target were mutually unsatisfiable; the agent resolved it in the only namespace-safe direction.  
  
### 2.3 🤖 Applied by Claude CLI build-fix phase  
  
- 🌱 **Spring Boot parent** 1.2.3.RELEASE → **2.7.18** (last javax-namespace Boot line)  
- 🧹 **Removed 11 hand-pinned Spring 4.1.6 dependencies** (`core`, `beans`, `context`, `context-support`, `web`, `webmvc`, `aop`, `expression`, `test`) + the duplicate `spring-test` declaration that had been emitting a malformed-POM warning on every build  
- 🧹 **Removed `cglib:cglib-nodep` 3.1** — Spring has shipped repackaged CGLIB since 3.2; the standalone jar only conflicts  
- 🧹 **Removed** the stale unused `spring.version` property (4.1.1.RELEASE) and the plain-HTTP `repo.spring.io/milestone` repository (blocked by Maven 3.9's HTTP blocker)  
- 🧪 **Spock** 1.0-groovy-2.4 → **2.3-groovy-3.0**; **Groovy** `groovy-all` 2.4.3 (a POM-only aggregate that contributes no classes) → `org.codehaus.groovy:groovy` 3.0.19  
- 🧪 **Pinned `junit-jupiter.version` = 5.9.3** so the parent-imported junit-bom supplies JUnit Platform 1.9.3 (Boot 2.7.18 defaults to 1.8.2, which Spock 2.3 cannot run on)  
- 🔌 **Added `gmavenplus-plugin` 3.0.2** (`compileTests`) — the highest-value change in the whole iteration  
- 🔌 **Configured `maven-surefire-plugin`** includes to cover `**/*Spec.java`  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version | Role |  
|---|---|---|  
| ☕ **Amazon Corretto JDK 17** | 17.0.21.1 (`/usr/lib/jvm/java-17-amazon-corretto.aarch64`) | Maven build JVM / compile + test target |  
| ☕ Amazon Corretto JDK 25 | 25.0.5.1+2-LTS | Default `java` on PATH (shell only — not the build JVM) |  
| 🔨 **Apache Maven** | 3.9.16 | Build orchestration |  
| 🔁 **OpenRewrite `rewrite-maven-plugin`** | **6.42.0** | Automated refactoring engine |  
| 📜 **Recipe** | `com.amazonaws.java.migrate.UpgradeToJava17` | AWS Java 17 migration recipe (chains `Java8toJava11` → `UpgradeBuildToJava17` → `UpgradePluginsForJava17` + static-analysis sub-recipes) |  
| 🤖 **Claude CLI (Claude Code)** | **2.1.335** | Autonomous build-fix, root-cause diagnosis, verification |  
| 🧠 **Model** | **`global.anthropic.claude-opus-5`** (Claude Opus 5, via Bedrock) | 1M context window · 46 turns · 27,132 thinking tokens · ~$3.44 |  
| 📚 Migration knowledge base | 38 domain docs (`/app/knowledge`) | Version-target matrix (doc 25), namespace guardrails, troubleshooting playbooks |  
  
---  
  
## 4. 💻 Code Changes  
  
**Diff footprint: 4 files, +54 / −103 lines** — a net *reduction*, because dependency management moved to the parent BOM.  
  
```  
 pom.xml                                                  | 141 +++++-------------  
 src/main/java/.../MainApplication.java                   |   2 +-  
 src/test/java/.../FileExamples.java                      |   6 +-  
 src/test/java/.../Sha512ShallowEtagHeaderFilter.java     |   8 +-  
```  
  
### 4.1 📄 `pom.xml` — the bulk of the work  
- 🌱 Parent `spring-boot-starter-parent` → 2.7.18; stripped `<version>` from all `spring-boot-starter-*` entries so they inherit  
- 🧹 Deleted 11 pinned `spring-*` deps, the duplicate `spring-test`, `cglib-nodep`, `groovy-all`, the stale `spring.version` property, and the HTTP milestone repo  
- ➕ Added `gmavenplus-plugin` 3.0.2, surefire `**/*Spec.java` includes, `junit-jupiter.version` 5.9.3, `spock.version` 2.3-groovy-3.0  
  
### 4.2 ☕ `MainApplication.java` *(OpenRewrite)*  
- `new Integer("1234")` → `Integer.valueOf("1234")` — removes the JDK 9+ deprecated-constructor warning that the pre-upgrade build was flagging  
  
### 4.3 🔐 `Sha512ShallowEtagHeaderFilter.java` — real Spring 5 API break  
- Spring 5 changed the `ShallowEtagHeaderFilter` extension hook: `generateETagHeaderValue(byte[])` → `generateETagHeaderValue(InputStream, boolean isWeak)`  
- Override updated to the new signature using `ByteStreams.toByteArray`; **SHA-512-of-body behaviour is byte-for-byte unchanged**  
  
### 4.4 🧪 `FileExamples.java` — the subtle one (root-caused, not patched over)  
- **Symptom:** once the Spock spec actually ran, 11 of 12 tests failed with `Status expected:<200> but was:<404>`  
- **Investigation:** the stub was reached with the *correct* UUID, same classloader, same class identity hash — yet the comparison failed. A `<clinit>` stack trace proved `FileExamples` was initialised **twice**: once inside the Groovy compiler's `URLClassLoader` and again at runtime in the app classloader, with different random UUIDs.  
- **Root cause:** Groovy 3's `org.apache.groovy.ast.tools.ExpressionUtils.transformInlineConstants` constant-folds `static final` fields **at compile time**. It reflectively read `TXT_FILE_UUID`, triggering `UUID.randomUUID()` in the compiler JVM, and baked that compile-time value into the spec's `TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'` constant. At runtime a *different* UUID was generated, so `FileStorageStub` never matched → 404. A Groovy 2.4 → 3.0 behavioural change, latent until the specs began compiling.  
- **Fix:** fixture UUIDs changed from `UUID.randomUUID()` to deterministic literals, so compile-time and runtime values agree  
- ✅ **Test integrity preserved:** no assertion relaxed, no tolerance widened, no test disabled, skipped, deleted or commented out. Verified: zero `@Disabled` / `@Ignore` / `skipTests` / `testFailureIgnore` anywhere in the tree.  
  
### 4.5 📈 Build & test trajectory (from the log)  
| Stage | Result |  
|---|---|  
| Pre-upgrade baseline (Java 8) | ✅ BUILD SUCCESS — but surefire 2.17 printed **no "Tests run" line: 0 tests executed** |  
| OpenRewrite pass | ✅ BUILD SUCCESS (34.3s), 2 files changed |  
| First `mvn compile` after POM rewrite | ✅ BUILD SUCCESS — 8 sources, `javac release 17` |  
| First `mvn test` after POM rewrite | ❌ BUILD FAILURE — **12 tests run, 11 failures** (specs executing for the first time; Groovy constant-folding bug) |  
| Final `mvn clean verify` | ✅ **BUILD SUCCESS — 12 tests run, 0 failures, 0 errors, 0 skipped** |  
  
### 4.6 ✔️ Verification evidence  
- 🌱 `dependency:tree` — Spring Framework **5.3.31** uniformly; no mixed or stale versions; no `cglib`; no `xml-apis` split-package jars  
- 🧪 Groovy 3.0.19 · Spock 2.3-groovy-3.0 · JUnit Platform 1.9.3 / Jupiter 5.9.3 — mutually compatible matrix  
- 🔒 `grep` for `jakarta.` across `src/` → **no matches**; `tomcat-embed-core` **9.0.83** supplies `javax.servlet`  
  *(Note: `jakarta.annotation-api` 1.3.5 and `jakarta.xml.bind-api` 2.3.3 appear transitively from Boot 2.7. These are Jakarta EE **8** artifacts that still ship the `javax.annotation.*` / `javax.xml.bind.*` packages — not EE 9+ namespace renames. The guardrail is intact.)*  
- 📦 `target/download-server-0.0.1-SNAPSHOT.jar` produced  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### 5.1 Measured (from OpenRewrite's own datatable)  
- 🔁 **40 minutes** — OpenRewrite's self-reported figure, exactly reconcilable with `SourcesFileResults`: **8 rows × 300s** (4 distinct POM recipes + 1 source recipe) = 2,400s. Every other row is a zero-saving marker entry.  
- ⚠️ This covers *only* the mechanical Java-version flip. It does **not** cover the Spring, Spock, Groovy or diagnostic work, none of which the recipe attempted.  
  
### 5.2 Estimated (agent phase — judgement-based, by scope and complexity)  
| Work item | Manual estimate | Why |  
|---|---|---|  
| 🌱 Boot 1.2 → 2.7 parent bump + pruning 11 pinned deps + BOM reconciliation | 2–4 h | Iterative; mixed-version classpaths fail at runtime, not compile time |  
| 🧪 Spock 1 → 2 + Groovy 2.4 → 3 + JUnit Platform alignment | 3–6 h | Classifier/version matrix is unforgiving; wrong pairings fail obscurely |  
| 🔌 Discovering `src/test/groovy` was never compiled | 1–2 h | Silent failure — a green build with zero tests looks like success |  
| 🔐 `ShallowEtagHeaderFilter` signature migration | 15–30 min | Straightforward once the compiler points at it |  
| 🧪 Root-causing the Groovy compile-time constant-folding 404 | 4–8 h | Pathological: same classloader, same class identity, correct UUID at the call site. Required a `<clinit>` stack trace to crack. Realistically a lost day for most engineers. |  
| ✔️ Dependency-tree hygiene + namespace verification | ~1 h | — |  
| **Subtotal (agent phase)** | **≈ 10–19 h** | **≈ 1.5–2.5 engineer-days** |  
  
### 5.3 Net  
- ⚡ **Actual elapsed:** 34s (OpenRewrite) + **11.6 min** (Claude CLI, 46 turns) ≈ **12 minutes of wall clock**  
- 📉 **Estimated manual equivalent:** **11–20 hours** (40 min mechanical + 10–19 h judgement work)  
- 🎯 **Effective compression: roughly 50–100×** on this module  
- 💰 **Cost:** $3.44 in model usage  
- 🧮 *Caveat: §5.1 is measured from tool output; §5.2 is a reasoned estimate, not an instrumented measurement. The dominant saving is diagnostic, not mechanical — exactly the category automated recipes do not address.*  
  
---  
  
## 6. 🚀 Next Steps  
  
### 6.1 🔍 Validation before merge  
1. 🚩 **Review the Spring decision first.** The configuration said `springBootTargetVersion=none`; the delivered artifact is on Boot 2.7.18 / Spring 5.3.31. Java 17 is unreachable on Spring 4.1, so this was necessary — but it is a scope expansion beyond the stated configuration and deserves explicit sign-off. **Recommended:** re-run with `springBootTargetVersion=2.7` so the recipe owns the change and the static verification gate actually emits a `Verified: effective Spring Framework version` line.  
2. 🧯 **Fix the pipeline's silent gap.** Because the Spring step was skipped, no gate checked the Spring/Java pairing. A Java-17 flip against Spring 4.1 would otherwise have shipped as "BUILD SUCCESS" and failed at first startup. Consider making the toolkit **hard-fail** when the Java target is 17+ and the effective Spring Framework version is < 5.3, regardless of `springBootTargetVersion`.  
3. 🏃 **Runtime smoke test — the main residual risk.** The application was never started (per run constraints). The Spock suite does load a full `@SpringBootApplication` context through `MockMvc`, covering component scan, auto-configuration and the MVC layer, but **embedded Tomcat startup, actuator endpoints and real HTTP streaming are unexercised.** Deploy to a dev environment and verify: context startup, `GET /download/{uuid}/{filename}` byte-for-byte, ETag/`If-None-Match` 304s, `If-Modified-Since` handling, `HEAD` semantics, `Content-Length`/`Content-Type`, and the Guava `RateLimiter` throttling path.  
4. 📋 **Confirm actuator endpoint paths changed.** Boot 1.x exposed actuator at the root (`/health`, `/info`); Boot 2.x moves everything under **`/actuator`**. Any external monitor, load-balancer health check or k8s probe pointing at `/health` **will break**. No `application.properties` exists to override this.  
5. 🪵 **`logback.xml` is non-standard** — it nests `<appender>` directly inside `<root>` rather than declaring it and using `<appender-ref>`. Logback 1.2 tolerates it and logging was observed working, so it was left untouched; worth normalising. Also note Boot 2.x would prefer `logback-spring.xml` for Spring-aware config.  
6. 🧪 **Treat the 12 now-live tests as newly-written.** They have never run in CI before this iteration. Confirm they pass in the CI environment, not just locally — the fixed fixture UUIDs make them deterministic, which they previously were not.  
  
### 6.2 📈 Improvement recommendations  
7. 🧭 **Boot 3 / jakarta is a separate iteration — do not bundle it.** The app now sits on the javax-terminal line. Moving to Boot 3.x forces a full `javax.*` → `jakarta.*` rename plus Tomcat 10.1+, and should only start once this 2.7 build is accepted and only if a jakarta target is actually selected.  
8. 🛡️ **Dependency-hygiene pass (deferred deliberately to keep the diff minimal):** `guava` **18.0** (2014) and `commons-io` **2.4** both compile and pass on Java 17 but carry known CVEs. When bumping Guava, note `Files.hash` is deprecated in modern releases (`Files.asByteSource(f).hash(fn)` replaces it), while `MediaType.charset()` still returns Guava's own `Optional`, so `ExistingFile.toMediaType` needs no change.  
9. 📦 **`spring-boot-maven-plugin` is not configured**, so `package` yields a plain 14 KB jar, not an executable fat jar. This matches pre-upgrade behaviour and was intentionally not added — but if this service is deployed standalone, it should be.  
10. 🧹 **Delete the committed `.DS_Store`** and add it to `.gitignore`.  
11. 🔗 **Replace the stub storage implementation.** `FileSystemStorage` is explicitly documented in-code as a stub that returns `logback.xml` for *any* UUID. Unrelated to the upgrade, but it means the non-test profile has no real storage backend.  
12. ⚙️ **Add a CI guard against silently-skipped tests.** The root failure class here — a test source root with no compiler plugin — produced a green build with zero tests for years. Configure `maven-surefire-plugin` with `<failIfNoSpecifiedTests>` / a minimum-test-count assertion so "0 tests executed" can never again read as success.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 16 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 5.242201  
