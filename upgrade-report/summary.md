# 📋 Executive Report — Java 17 Upgrade: `download-server`  
  
**Module:** `com.nurkiewicz.download:download-server:0.0.1-SNAPSHOT`  
**Iteration:** 2 · **Engine:** `OPENREWRITE_WITH_CLAUDE_CLI` · **Baseline commit:** `73556be`  
**Date:** 2026-12-10 · **Wall-clock:** ~15 min · **Final state:** ✅ `mvn clean verify` BUILD SUCCESS, 12/12 tests passing, zero compilation errors  
  
---  
  
## 1. 🎯 Executive Summary  
  
This iteration took a 2015-era Spring Boot 1.2.3 / Spring 4.1.6 file-download service to **Java 17** and landed it green. The automated OpenRewrite pass did the narrow, mechanical part of the job — it rewrote the Maven compiler configuration to `release 17`, bumped the compiler plugin and `commons-codec`, and replaced one deprecated boxing constructor. It did **not** touch Spring: the log records `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`, so no Spring recipe ran and OpenRewrite left the project on Boot 1.2.3 / Spring 4.1.6. Everything beyond that was completed in the Claude CLI agent phase, which raised the stack to **Spring Boot 2.7.18 / Spring Framework 5.3.31 on the javax namespace**, rebuilt the dead Groovy/Spock test tier so it actually executes, and fixed the real defects that surfaced once tests ran. ⚠️ The single most consequential finding is that the **pre-upgrade build was a false green**: the toolkit's own `test-inventory/before.json` recorded `{"files":0,"tests":[]}` and the baseline `surefire:2.17` run produced no test output, because no Groovy compiler plugin existed — the project's only test file had never been compiled or run. The upgrade both modernised the runtime and turned 0 executing tests into 12 passing ones, so this iteration delivered verification capability that did not previously exist.  
  
---  
  
## 2. 🔧 Application Changes  
  
### ✅ Applied by OpenRewrite (recipe `com.amazonaws.java.migrate.UpgradeToJava17`)  
  
Only **2 of 13** source files received actual textual edits — confirmed by the log's `Changes have been made to …` entries and by `git status` at agent start:  
  
- 📄 **`pom.xml`**  
  - `UseMavenCompilerPluginReleaseConfiguration` → `<source>1.8</source>/<target>1.8</target>` replaced with `<release>${java.version}</release>`  
  - `UpdateMavenProjectPropertyJavaVersion` → added `java.version=17` property  
  - `UpgradePluginVersion` → `maven-compiler-plugin` 3.0 → 3.16.0  
  - `UpgradeDependencyVersion` → `commons-codec` 1.10 → 1.17.2 (recipe arg `newVersion=1.17.x`)  
- 📄 **`MainApplication.java`**  
  - `PrimitiveWrapperClassConstructorToValueOf` → `new Integer("1234")` → `Integer.valueOf("1234")`  
- 📊 Run profile: **1 cycle**, 115 `SourcesFileResults` rows, self-reported **"Estimate time saved: 40m"**, completed in 35s  
- ℹ️ The other 11 files appear in `SourcesFileResults` **only** as `UpgradeJavaVersion` LST-marker rows with `estimatedTimeSaving=0` — metadata, **not** code changes. They should not be counted as modified files.  
- ⚠️ Two repositories were unreachable during the run: `http://repo.spring.io/milestone/` and `https://repository.apache.org/snapshots`  
  
### ⚠️ Spring: no target requested, so the automated Spring step was skipped  
  
- 🚫 Log line 91: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)` — **no Spring recipe executed**  
- 🚫 The log contains **no** `Verified: effective Spring Framework version …` line and **no** `WARNING (static): lowest effective Spring Framework version …` line. Those gates never ran, so **no toolkit verification of the Spring version exists in this log**  
- 📌 Net effect of the automated pass alone: Spring would have remained at **Boot 1.2.3.RELEASE / Spring 4.1.6.RELEASE** — unusable on Java 17, since Spring 4.1's CGLIB/ASM cannot read class-file v61 (compiles, then fails at startup)  
  
### ✅ Completed in the Claude CLI agent phase (the backstop)  
  
- ⬆️ Parent `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18** — the last Boot line supporting Java 17 while staying on `javax.*`  
- 🧹 Deleted all **10 hand-pinned `spring-*:4.1.6.RELEASE`** dependencies plus a **duplicate `spring-test`** declaration (a malformed-POM warning present in the baseline log) and `cglib:cglib-nodep:3.1`  
- 🧪 Rebuilt the Groovy/Spock test tier as a unit: `groovy-all:2.4.3` → modular `org.codehaus.groovy:groovy` (3.0.19, BOM-managed), Spock `1.0-groovy-2.4` → `2.3-groovy-3.0`, added `gmavenplus-plugin:3.0.2` (`compileTests`), added surefire `**/*Spec.java` includes, and pinned `junit-jupiter.version=5.9.3` so Boot's junit-bom import stops downgrading the JUnit Platform below Spock 2.3's floor  
- 🔗 Adapted `Sha512ShallowEtagHeaderFilter` to Spring 5.3's changed extension hook  
- 🐛 Fixed a latent test-fixture defect that caused 11 of 12 tests to fail with 404 (see §4)  
- 🗑️ Removed the HTTP-blocked `repo.spring.io/milestone` repository (Maven 3.9 blocks plaintext HTTP by default)  
- 📈 `commons-io` 2.4 → 2.18.0 and `guava` 18.0 → 33.4.0-jre, per the knowledge base's Java 17 floors  
  
### 📐 Verified outcomes (evidence in log)  
  
| Check | Result | Evidence |  
| --- | --- | --- |  
| Build | ✅ BUILD SUCCESS | `mvn clean verify` |  
| Tests | ✅ 12/12 passing | was **0 executing** (`before.json: files:0`) |  
| Spring Framework | ✅ 5.3.31 uniformly | `mvn dependency:list` (agent-run, **not** a toolkit gate line) |  
| Spring Boot | ✅ 2.7.18 | BOM-managed, no pinned `spring-*` |  
| Namespace | ✅ javax preserved | zero `jakarta.` refs in `src/`; Tomcat 9 ships `javax/servlet` |  
| Business logic | ✅ unchanged | entire `src/main/` diff is the one `Integer.valueOf` line |  
  
---  
  
## 3. 🛠️ Tools Used  
  
- ☕ **Java SDK**  
  - Build JDK: **Amazon Corretto 17.0.21.1** (aarch64) — `JAVA_HOME=/usr/lib/jvm/java-17`  
  - Container default on `PATH`: **Amazon Corretto 25.0.5.1 LTS** (not used for the build)  
  - Compile target: `release 17`  
- 🏗️ **Apache Maven 3.9.16** (`/opt/maven`), `MAVEN_ARGS=-ntp`; no mirror or proxy configured, default plaintext-HTTP blocker active  
- 🔄 **OpenRewrite `rewrite-maven-plugin:6.42.0`**  
  - Active recipe: `com.amazonaws.java.migrate.UpgradeToJava17` (AWS Transform Java migration catalog)  
  - Sub-recipes that fired: `Java8toJava11`, `UpgradeToJava8`, `UpgradeBuildToJava11/17`, `UpgradePluginsForJava11/17`, `UpgradeJavaVersion`, `UseMavenCompilerPluginReleaseConfiguration`, `UpdateMavenProjectPropertyJavaVersion`, `UpgradePluginVersion`, `UpgradeDependencyVersion`, `PrimitiveWrapperClassConstructorToValueOf`  
  - Data tables emitted: `SourcesFileResults.csv`, `RecipeRunStats.csv`  
  - ❌ No Spring recipe (`UpgradeSpringBoot_2_7` / `UpgradeSpringFramework_5_3`) was run  
- 🤖 **Claude CLI 2.1.335 (Claude Code)** — model **`global.anthropic.claude-opus-5`** (Claude Opus 5, via Amazon Bedrock)  
  - 6 turns · ~584s API time · **$4.65** total · 0 permission denials · 0 subagents  
  - Context: 1,000,000-token window; 5.08M cache-read / 148K cache-creation tokens  
- 📚 **Migration knowledge base** (38 docs) — doc 25 (Spring version targets), doc 11 (Java 17 dependency floors), doc 14 (testing), doc 16 (Maven)  
- 🧠 **5 pre-applied toolkit learnings** — all pointed to Boot 2.7.x over 3.x and to rebuilding the Groovy/Spock stack as a unit; both were followed  
- 📦 **Runtime envelope** — 4 GB container limit, 1.02 GB peak, **0 OOM kills**, 16 CPUs  
  
---  
  
## 4. 💻 Code Changes  
  
**Scope: 4 files modified + 1 report added. `src/main/` business logic untouched apart from the one OpenRewrite boxing fix.**  
  
- 📄 **`pom.xml`** — 60 insertions / 106 deletions (net −46 lines, a materially simpler POM)  
  - Parent → 2.7.18; starters made versionless to inherit the BOM  
  - 10 pinned `spring-*` deps + duplicate `spring-test` + `cglib-nodep` removed  
  - Groovy/Spock/gmavenplus/surefire/junit-bom alignment added  
  - Remaining explicit `<version>` tags: parent, 3 build plugins, 3 non-Boot libs, Spock behind one shared property  
- 📄 **`src/main/java/.../MainApplication.java`** — 1 line, OpenRewrite's `Integer.valueOf("1234")`  
- 📄 **`src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`** — Spring 5.3 changed the ETag hook from `generateETagHeaderValue(byte[])` to `generateETagHeaderValue(InputStream, boolean isWeak)`. Adapted to the new signature, retaining SHA-512 behaviour and now honouring the `isWeak` flag.  
- 📄 **`src/test/java/.../FileExamples.java`** — 🐛 **the substantive bug fix.** `TXT_FILE_UUID` / `NOT_FOUND_UUID` changed from `UUID.randomUUID()` to fixed literals.  
  - **Symptom:** once the Spock suite actually compiled, 11 of 12 tests failed with HTTP 404.  
  - **Root cause:** the Groovy compiler constant-folds the spec's `static final String TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'`. To fold it, it loads `FileExamples` on the *compiler's* classpath and runs its static initializer in the **build JVM**, then freezes the result into the class file as a `ConstantValue`. Proven with `javap -v`: the constant pool held the literal `/download/f53509a8-…/file.txt` and the field had **no `putstatic`** anywhere in the bytecode. At test runtime a *fresh* random UUID was generated, so the request URL could never match the stub's expected UUID.  
  - **Fix:** deterministic UUIDs make build-time and run-time agree. The two values remain distinct, so the 404 path is still exercised.  
- 🧪 **Test integrity preserved** — no test was deleted, skipped, disabled, or had an assertion loosened. All 12 original assertions remain intact and now genuinely execute.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
> 📏 Basis: OpenRewrite's own self-reported figure plus a scope-and-complexity estimate for the agent phase. Treat the agent-phase numbers as an informed estimate, not a measurement.  
  
| Work item | Automated | Est. manual effort |  
| --- | --- | --- |  
| 🔄 Compiler config, plugin + codec bumps, boxing fix | OpenRewrite (35s) | **40 min** *(OpenRewrite's own figure)* |  
| ⬆️ Boot 1.2.3 → 2.7.18, strip 10 pinned deps, BOM reconciliation | Agent | 4–8 h |  
| 🧪 Groovy 2.4→3.0 + Spock 1.0→2.3 + gmavenplus + surefire + junit-bom | Agent | 4–8 h |  
| 🔗 Spring 5.3 ETag hook signature change | Agent | 0.5–1 h |  
| 🐛 Groovy constant-folding 404 diagnosis (bytecode-level) | Agent | 4–16 h |  
| 🔍 Namespace/BOM/dependency-tree verification | Agent | 1–2 h |  
  
- ⚡ **Total elapsed: ~15 minutes** wall-clock (OpenRewrite 35s + agent phase ~10 min)  
- 📉 **Estimated manual equivalent: ~2–4.5 engineer-days** (≈14–35 h)  
- 💰 **Compute cost: $4.65**  
- 🎖️ **Highest-leverage item: the 404 diagnosis.** It is invisible in source — identifying it required inspecting the compiled class file's constant pool. A developer without that instinct could plausibly lose days, or (worse) "fix" it by deleting or weakening the failing tests.  
- ⚠️ **Honest caveat:** the 40-minute OpenRewrite figure covers only 2 edited files. The large majority of real value in this iteration came from the agent phase, **not** the recipe — this was not a case where automation did most of the work.  
  
---  
  
## 6. 🚦 Next Steps  
  
### 🔍 Validation required before merge  
  
- 🚀 **Smoke-test the running application.** Verification so far is compile + unit tests only; the app was never started (per upgrade policy). Boot 1.x → 2.7 changes actuator paths and defaults — the log shows `Exposing 1 endpoint(s) beneath base path '/actuator'`. Exercise `GET /download/{uuid}` and `/download/{uuid}/{filename}` against a real server.  
- 🧊 **Re-run the suite from a clean clone on a different machine.** The constant-folding fix removes a build-JVM/run-JVM coupling; confirm determinism independently.  
- 📥 **Verify large-file download behaviour end-to-end.** `ThrottlingInputStream` + Guava `RateLimiter` + `InputStreamResource` streaming is untested by the suite; the Guava 18 → 33.4.0 jump is a real change under that path.  
- 🏷️ **Confirm ETag / `If-None-Match` / `If-Modified-Since` semantics on the real server.** MockMvc does not exercise the servlet container's header handling, and Spring 5.3 changed ETag internals.  
- 🧮 **Confirm `Sha512ShallowEtagHeaderFilter` is genuinely unused** before relying on its new `isWeak` behaviour — it currently has no test coverage.  
  
### 🧭 Recommended improvements  
  
- ⚙️ **Set `springBootTargetVersion=2.7` for this module in future runs.** It was `none`, so the toolkit skipped Spring entirely and the agent had to carry the whole framework upgrade manually. Setting it would let the recipe do the mechanical bump *and* would emit the `Verified: effective Spring Framework version …` gate line that this log lacks.  
- 🚨 **Treat "0 tests discovered" as a hard build failure.** `before.json` recorded `files:0, tests:0` and the baseline still reported BUILD SUCCESS. A green build with no executing tests is the most dangerous state in a migration — it hid a broken test tier for the entire life of this project.  
- 🧹 **Address the `Guava Files.hash` deprecation.** `FileSystemPointer` still emits a deprecation warning; `Files.asByteSource(target).hash(Hashing.sha512())` is the replacement. Deferred to avoid touching working logic.  
- 🗑️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`** — wire it in with a test, or delete it as dead code. It sits in a `org.springframework.web.filter` package under `src/test/java`, which is a packaging smell.  
- 🔎 **Review whether `commons-codec` is still needed** — no usage was found in `src/`; it was retained rather than removed.  
- 🧱 **Do not chase Boot 3.x in the same change.** That forces the full `javax` → `jakarta` rename plus Spring Security and config-property rewrites. Ship this green Boot 2.7 / Java 17 build first, then treat Boot 3 as a separate iteration.  
- 🌐 **Consider configuring a Maven mirror.** Two repositories were unreachable during the OpenRewrite run; a mirror would make dependency resolution reproducible and faster.  
- 🔐 **Review log hygiene.** The requested `env` diagnostic prints `AWS_BEARER_TOKEN_BEDROCK` (a live Bedrock key) into the job transcript. The environment defines redaction helpers for exactly this value — confirm they are applied to any persisted log or artifact.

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

💳 Estimated Claude CLI usage (USD): 6.906826  
