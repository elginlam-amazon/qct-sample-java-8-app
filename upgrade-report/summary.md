# 📊 Java 17 Upgrade — Executive Report  
  
**Project:** `com.nurkiewicz.download:download-server` (`0.0.1-SNAPSHOT`)  
**Iteration:** 2 · **Date:** 2026-12-15 · **Baseline commit:** `73556be`  
**Engine:** `OPENREWRITE_WITH_CLAUDE_CLI` · **Source log:** `/data/iteration-2/code-upgrade.log`  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **Outcome: successful.** The application was taken from a Java 8 / Spring Boot 1.2.3 baseline to a **Java 17** build that compiles with **zero errors**, packages a Boot executable JAR, and passes **12 of 12 tests**. Final verification in the log: `mvn clean verify` → `BUILD SUCCESS`, `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`, bytecode `major version: 61` (Java 17).  
- 🤖 **Two-phase execution.** An **OpenRewrite** recipe pass handled the mechanical Java-level work (34 s, `BUILD SUCCESS`), touching only 2 files. A **Claude CLI (Opus 5)** build-fix phase then did the substantive work across 50 turns / ~10.5 min.  
- ⚠️ **Important scoping fact — the Spring upgrade was NOT performed by OpenRewrite.** The log states plainly: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. No `UpgradeSpringBoot_*` or `UpgradeSpringFramework_*` recipe appears anywhere in the `SourcesFileResults` data table.  
- 🔍 **No automated Spring verification gate ran.** Because the Spring step was not requested, the log contains **neither** a `Verified: effective Spring Framework version…` line **nor** a `WARNING (static): lowest effective Spring Framework version is …` line. There is no toolkit-generated attestation of the Spring version in this iteration.  
- ✅ **Spring nevertheless reached the javax target — via the agent, not the recipe.** The Claude CLI phase moved `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18**. Evidence captured in the log is a `mvn dependency:tree` showing `org.springframework:spring-web:jar:5.3.31` / `spring-core:jar:5.3.31` and `tomcat-embed-core:jar:9.0.83`. **Effective Spring Framework = 5.3.31 (≥ 5.3) ✔, namespace = javax ✔.** See §6 for the resulting validation gap.  
- 🧪 **A real latent defect was found and fixed, not papered over.** Enabling the Groovy/Spock suite (which had never actually compiled or run) exposed 11 of 12 specs failing with HTTP 404; root cause was diagnosed at the bytecode level and fixed in product-faithful fashion. No test was deleted, skipped, or weakened.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Build & platform  
- ⬆️ `java.version` property **added** and set to `17`; compiler switched from `<source>1.8</source>/<target>1.8</target>` to `<release>${java.version}</release>`.  
- ⬆️ `maven-compiler-plugin` **3.0 → 3.16.0** (OpenRewrite), then the hard pin was **dropped entirely** by the fix phase so the version is inherited from the Boot parent (resolved to **3.10.1**).  
- ⬆️ `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18** — the last Boot line that supports Java 17 *and* stays on `javax.*`.  
- ➕ `spring-boot-maven-plugin` declared explicitly (required in Boot 2.x for repackaging).  
  
### Dependency reconciliation  
- 🧹 Removed **9 hand-pinned `4.1.6.RELEASE` Spring Framework artifacts** (`spring-core`, `-beans`, `-context`, `-context-support`, `-aop`, `-web`, `-webmvc`, `-expression`, `-test`) — all now resolve from the Boot BOM at **5.3.31**.  
- 🧹 Removed the stale `spring.version=4.1.1.RELEASE` property (dead, never referenced).  
- 🧹 Fixed an **invalid POM**: duplicate `org.springframework:spring-test` declaration (log line 5 — `'dependencies.dependency.(groupId:artifactId:type:classifier)' must be unique`).  
- 🧹 Removed `cglib:cglib-nodep:3.1` — Spring has repackaged cglib/asm internally since Spring 4.  
- 🧹 Removed the `http://repo.spring.io/milestone/` repository (two access failures logged at lines 53–54; plain HTTP is blocked by Maven's default mirror).  
- ⬆️ `commons-codec` **1.10 → 1.17.2** (OpenRewrite `UpgradeDependencyVersion`).  
- 🔒 Deliberately **not** bumped (building and internally consistent): `guava:18.0`, `commons-io:2.4`.  
  
### Test stack (rebuilt as a unit)  
- ⬆️ `groovy-all:2.4.3` → modular `org.codehaus.groovy:groovy` (BOM-managed **3.0.19**).  
- ⬆️ Spock **1.0-groovy-2.4 → 2.3-groovy-3.0** (`spock-core` + `spock-spring`, single `${spock.version}` property).  
- ➕ `gmavenplus-plugin:3.0.2` with the `compileTests` goal — **`src/test/groovy` had never been compiled before**.  
- ➕ Surefire `<includes>` extended with `**/*Spec.java` — the class is `DownloadControllerSpec` inside `DownloadControllerTest.groovy`, so default patterns would have left the build green with zero Groovy tests.  
- ⚙️ `junit-jupiter.version` overridden to `5.9.3` (Spock 2.3 compiles against the JUnit Platform from `junit-bom` 5.9; Boot 2.7.18 manages 5.8.2).  
  
### 🚫 Explicitly not changed  
- ❌ **No `javax.*` → `jakarta.*` migration.** Namespace guardrail respected end-to-end: `grep` over `src/` returned *"no javax/jakarta imports in sources"*, and the runtime stays on `tomcat-embed-core:9.0.83` (Servlet 4, javax). The `jakarta.annotation-api:1.3.5` / `jakarta.xml.bind-api:2.3.3` artifacts that Boot 2.7 pulls in are Jakarta EE 8 coordinates that still ship `javax.*` packages — not a namespace crossing.  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version | Role in this run |  
| --- | --- | --- |  
| ☕ **Amazon Corretto JDK 17** | `17.0.21.1` | JVM running Maven; compile target `--release 17` → class-file **major 61** |  
| ☕ JDKs available on image | 8 / 11 / 17 / 21 / 25 | 25.0.5.1 is the default shell JVM; Maven pinned to Corretto 17 |  
| 📦 **Apache Maven** | `3.9.16` | Build driver (`clean verify`, `dependency:tree`) |  
| 🔁 **OpenRewrite `rewrite-maven-plugin`** | `6.42.0` | Automated recipe pass — `BUILD SUCCESS` in **34.183 s** |  
| 📜 **Recipe: `com.amazonaws.java.migrate.UpgradeToJava17`** | AWS Transform | Java-level migration; self-reported **"Estimate time saved: 40m"** |  
| 🤖 **Claude CLI (Claude Code)** | `2.1.335` | Autonomous build-fix & report phase |  
| 🧠 **Model: Claude Opus 5** | `global.anthropic.claude-opus-5` (Bedrock) | 50 turns · 10 m 32 s · 37,478 output tokens (24,343 thinking) · $3.69 |  
| 🧪 Spock / Groovy / GMavenPlus | `2.3-groovy-3.0` / `3.0.19` / `3.0.2` | Test tooling introduced to make the suite executable |  
  
**OpenRewrite sub-recipes that actually produced changes** (per the `[WARNING] Changes have been made…` block and `SourcesFileResults.csv`):  
- 🔹 `UpdateMavenProjectPropertyJavaVersion` → added `java.version=17`  
- 🔹 `UseMavenCompilerPluginReleaseConfiguration` → `source`/`target` → `release`  
- 🔹 `UpgradePluginVersion` (×2, Java 11 + Java 17 passes) → compiler plugin 3.0 → 3.16.0  
- 🔹 `UpgradeDependencyVersion {commons-codec → 1.17.x}` → 1.17.2  
- 🔹 `PrimitiveWrapperClassConstructorToValueOf` → `new Integer("1234")` → `Integer.valueOf("1234")`  
- ℹ️ `UpgradeJavaVersion` appears against all 13 source files in the data table, but that is a **marker/metadata** update — only 2 files received textual edits.  
  
---  
  
## 4. 💻 Code Changes  
  
### 🤖 Applied by OpenRewrite — **2 files**  
- 📄 `pom.xml` — Java version property, compiler `release` config, plugin bump, `commons-codec` bump.  
- 📄 `src/main/java/.../MainApplication.java` — `new Integer("1234")` → `Integer.valueOf("1234")` (deprecated-for-removal boxing constructor).  
  
### 🧠 Applied by the Claude CLI fix phase — **3 files + 1 new**  
- 📄 `pom.xml` — the full Boot 1.2.3 → 2.7.18 migration and dependency reconciliation described in §2.  
- 📄 `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` — **the only hard compilation error in the Java sources.** Spring changed the hook signature between 4.1 and 5.3:  
  ```java  
  // Spring 4.1  
  protected String generateETagHeaderValue(byte[] bytes)  
  // Spring 5.3  
  protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException  
  ```  
  Rewritten against the new signature; still emits the quoted SHA-512 of the body, and now honours the `W/` weak-ETag prefix the base class expects.  
- 📄 `src/test/groovy/.../DownloadControllerTest.groovy` — **one word changed**: `private static final String TEXT_FILE` → `private static String TEXT_FILE` (plus an explanatory comment). No assertion, expectation, or tolerance was altered.  
  - 🐛 **Root cause (diagnosed via `javap` on the generated class file):** `groovyc` evaluates a `static final String` initializer **at compile time** and emits the result as a `ConstantValue` class-file attribute. The URL is built from `FileExamples.TXT_FILE_UUID = UUID.randomUUID()`, so the baked constant held a UUID generated inside the *compiler's* JVM — it could never equal the one generated at test runtime. `FileStorageStub.findFile` therefore returned `Optional.empty()` and **11 of 12 specs got HTTP 404**. Dropping `final` moves the initializer into `<clinit>` and the UUIDs align.  
- 📄 `summary.md` (new, in the repo) — technical change log and follow-ups.  
  
### 📈 Test-coverage delta (the headline change)  
- 📉 **Before:** `test-inventory/before.json` = `{"files":0,"tests":[]}`; `initial-build.log` shows `surefire:2.17:test` running with **no `Tests run:` line at all**. The Groovy specs were dead weight — no Groovy compiler plugin existed, so `src/test/groovy` was never compiled.  
- 📈 **After:** `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`.  
- 🎉 **Net: 0 → 12 executing tests.** The upgrade did not merely preserve the safety net; it created one.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
**Automated elapsed time: ~11.5 minutes** (initial build 08:34:43 → final result 08:45:52), of which OpenRewrite 34 s and Claude CLI 10 m 32 s.  
  
| Work item | Est. manual effort | Automated | Basis |  
| --- | --- | --- | --- |  
| 🔹 Java level, compiler plugin, boxing API | **~0.7 h** | 34 s | OpenRewrite's own "Estimate time saved: 40m" |  
| 🔹 Boot 1.2.3 → 2.7.18 parent + reconciling 12 dependency declarations | **2 – 4 h** | ~3 min | 9 Spring pins + duplicate decl + cglib + dead repo |  
| 🔹 Spring 4.1 → 5.3 API break (`ShallowEtagHeaderFilter`) | **0.5 – 1 h** | ~1 min | Signature change needs API archaeology |  
| 🔹 Groovy/Spock stack rebuild (4 interlocking parts) | **3 – 5 h** | ~2 min | Groovy 2.4→3.0, Spock 1.0→2.3, GMavenPlus, surefire discovery, JUnit-Platform alignment |  
| 🔹 `groovyc` `ConstantValue` 404 diagnosis | **4 – 8 h** | ~4 min | Bytecode-level root cause; the classic "lose a day to it" bug |  
| **TOTAL** | **≈ 10 – 19 h (1.5 – 2.5 dev-days)** | **≈ 11.5 min** | **≈ 50 – 100× compression** |  
  
- 💡 OpenRewrite alone accounts for ~0.7 h of the saving; **the remaining ~9–18 h came from the agentic fix phase**, which is where the non-mechanical work (Spring parent migration, API break, test-stack rebuild, defect diagnosis) actually happened.  
- 💰 Compute cost for the agentic phase: **$3.69** — a very favourable ratio against 1.5–2.5 engineer-days.  
- ⚖️ Estimates are judgement-based, scaled to this codebase (8 main + 4 test sources, 1 Maven module). A larger multi-module estimate would not scale linearly.  
  
---  
  
## 6. ✅ Next Steps  
  
### 🔬 Validation to perform before merge  
- 🚨 **Close the Spring verification gap (highest priority).** This iteration ran with `springBootTargetVersion=none`, so the toolkit's Spring gate never executed and the log contains **no** `Verified: effective Spring Framework version…` attestation. The 5.3.31 result rests on an ad-hoc `mvn dependency:tree` captured mid-session. **Re-run the iteration with `springBootTargetVersion=2.7`** so the Spring upgrade is in-scope for the recipe and the static gate produces a first-class verification line.  
- 🧯 **Runtime smoke test.** Nothing in this run started the application (correctly — the policy forbids it). A green compile plus MockMvc specs does **not** prove boot-up. Start the JAR in a test environment and exercise `GET`/`HEAD /download/{uuid}/{filename}` end-to-end, including the 304/ETag and `If-Modified-Since` paths.  
- 📡 **Actuator exposure regression.** Boot 2.x relocates endpoints under `/actuator` and exposes only `health` (plus `info`) over HTTP by default. There is **no `application.properties`/`yml` in this project**, so nothing was migrated. Any monitoring that scraped `/metrics`, `/env`, `/beans`, … will silently 404 until `management.endpoints.web.exposure.include` is set.  
- 🔁 **Confirm the Groovy test count stays non-zero in CI.** The suite was previously green-with-zero-tests; assert `Tests run: 12` (or a minimum count) in the pipeline so that failure mode cannot return.  
- 📥 **Review the two OpenRewrite repo-access warnings** (`repo.spring.io` over HTTP, `repository.apache.org/snapshots`) — both are now moot since the offending repository was removed, but confirm no internal mirror relied on them.  
  
### 🚀 Improvement recommendations  
- ⚠️ **`HttpMethod` controller argument is a future blocker.** `DownloadController.redirect/download` accept an `HttpMethod` parameter. The resolver works in Spring 5.3 but was **removed in Spring 6 / Boot 3**. Switch to `HttpServletRequest#getMethod()` or split the GET and HEAD mappings *before* any jakarta hop.  
- 📅 **Boot 2.7 is end-of-life.** It is the correct and only javax landing point for Java 17, but it should be treated as a waypoint. Plan `Boot 3.x + jakarta` (and Java 21+) as a **separate iteration** once this one is merged and verified.  
- 🧹 **Prune dead dependencies.** `commons-codec:1.17.2` is referenced by **no source file** yet overrides the Boot-managed 1.15 — a removal candidate. `commons-io:2.4` is used only for the `FileUtils.ONE_MB` constant.  
- 🕰️ **Modernise Guava when convenient.** `guava:18.0` (2014) was deliberately left alone, but `ExistingFile.toMediaType` depends on `com.google.common.base.Optional.transform(..).or(..)` and `FileSystemPointer` on the deprecated `Files.hash(File, HashFunction)`. Both need rework whenever Guava is bumped — do it as its own change, not inside a JDK upgrade.  
- 🧽 **Remove dead code.** `Integer temp = Integer.valueOf("1234");` in `MainApplication.main` is an unused pre-existing artefact (OpenRewrite modernised it rather than deleting it). Safe to delete.  
- 🧭 **Add the Groovy compiler plugin to the project template.** The "tests exist but silently never compile" failure mode persisted across the entire history of this repo. A build-level assertion on non-zero test count would have caught it years ago.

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

💳 Estimated Claude CLI usage (USD): 5.454121  
