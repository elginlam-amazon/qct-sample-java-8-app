# ☕ Java 17 Upgrade — Executive Report  
  
**Project:** `com.nurkiewicz.download:download-server` · **Iteration:** 7 · **Date:** 2026-12-10  
**Final build status:** ✅ `BUILD SUCCESS` — 0 compilation errors, 0 warnings, **12/12 tests passing**  
**Spring upgrade status:** ⚠️ **Not performed by the pipeline** — see §1 and §6  
  
---  
  
## 1. 📋 Executive Summary  
  
- 🎯 This cycle took a legacy **Spring Boot 1.2.3 / Spring Framework 4.1.6** file-download service to **Java 17**, finishing with a fully green `mvn clean verify`: 8 main + 4 test sources compiling at `release 17` (bytecode major version 61), 12 of 12 tests passing, and an executable Spring Boot jar.  
- ⚠️ **The automated Spring upgrade did not run at all.** The log states it plainly: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. **No `Verified: effective Spring Framework version…` line and no `WARNING: …still < 5.3` line exist anywhere in the log** — the verification gate never activated. The OpenRewrite data tables contain **zero Spring recipes**; the only recipes that changed anything were the Java-version family plus one static-analysis rule.  
- 📌 **Therefore the Spring outcome must be recorded as agent-applied and NOT pipeline-verified.** The repository *does* now resolve to **Boot 2.7.18 / Spring Framework 5.3.31** uniformly across all nine `spring-*` artifacts — but that was achieved by **hand-editing the POM inside the agent**, evidenced only by `mvn dependency:tree` and a green build. **No recipe and no pipeline assertion backs it.** It needs reviewer confirmation, and the pipeline should be re-run with `springBootTargetVersion=2.7` to obtain recipe-backed provenance (§6).  
- 🔍 The automated pass was genuinely narrow: OpenRewrite changed **exactly two files** — `pom.xml` and one line of `MainApplication.java`. Everything else (the framework migration, the Groovy/Spock toolchain, the executable-jar regression, and a latent defect) was agent work.  
- 🧪 The most valuable finding was **not a compile error**. The project's only test suite — a 12-case Spock specification — had **never been compiled or executed**: the baseline build ran `surefire:2.17` and executed zero tests while still reporting success. Wiring it up exposed a real defect that 11 of the 12 specs then caught (§4).  
- 🔒 The **`javax.*` namespace is preserved end to end** — zero `jakarta.*` source imports, Tomcat embed 9.0.83 (`javax/servlet`). This is the correct namespace-safe target for Java 17, and matches the job configuration (`jakartaEeTarget: none`).  
- 📦 Outcome: **zero business-logic changes**, four files touched, a single BOM governing every Spring version.  
  
---  
  
## 2. 🔧 Application Changes  
  
### ⬆️ Framework & runtime (agent-applied, not recipe-applied)  
- 🌱 **`spring-boot-starter-parent` 1.2.3.RELEASE → 2.7.18** — the last javax-based Boot line, which supports Java 17 while keeping `javax.*`. Boot 3.x was deliberately rejected: it would force a `javax` → `jakarta` rewrite in the same change.  
- 🧹 **Removed all nine hand-pinned `spring-*` 4.1.6.RELEASE dependencies** (`core`, `beans`, `context`, `context-support`, `web`, `webmvc`, `aop`, `expression`, `test`) plus pinned starter versions, so the parent BOM is the single source of truth. Leftover pins are the classic cause of mixed Spring 4/5 classpaths that compile cleanly but fail at runtime with `NoSuchMethodError`.  
- 🩹 **Fixed a pre-existing malformed POM** — the baseline declared `spring-test` twice; Maven warned verbatim: *"duplicate declaration of version 4.1.6.RELEASE @ line 144"*.  
- 🗑️ **Dropped `cglib:cglib-nodep:3.1`** — Spring 5 bundles repackaged CGLIB; the standalone artifact (and its ASM 5) only conflicts on Java 17.  
- 🔓 **Removed the `http://repo.spring.io/milestone/` repository** — plaintext HTTP, blocked by default in Maven 3.9, and the log shows it failing anyway: `Failed to access maven repository http://repo.spring.io/milestone/`.  
- 🧯 **Dropped the stale `spring.version=4.1.1.RELEASE` property** — unreferenced and actively misleading in a Boot 2.7 POM.  
  
### 🧬 Test toolchain (previously non-functional)  
- 🔼 **Groovy 2.4.3 → 4.0.28** (coordinates moved `org.codehaus.groovy` → `org.apache.groovy`) and **Spock 1.0-groovy-2.4 → 2.3-groovy-4.0**, both corrected to `test` scope (Groovy had wrongly been a `compile` dependency). Groovy 2.4 can neither compile nor run on Java 17.  
- 🔌 **Added `gmavenplus-plugin` 3.0.2** (`addTestSources` + `compileTests`) — the missing piece that made `src/test/groovy` compile for the first time.  
- 🎯 **Added Surefire `<includes>` for `**/*Spec.java`** (defaults retained) — required because the file is named `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`, which Surefire's defaults never match.  
- 📦 **Added `spring-boot-maven-plugin`** — Boot 1.x's parent bound `repackage` automatically, but from 2.x the plugin sits only in `<pluginManagement>`, so the upgrade had **silently stopped producing a runnable jar**. Restored: `Main-Class: JarLauncher`, `Start-Class: com.nurkiewicz.download.MainApplication`, 36 nested libraries.  
  
### 📚 Libraries  
- 🔼 `commons-codec` 1.10 → **1.17.2** — the one dependency bump OpenRewrite applied (`UpgradeDependencyVersion {commons-codec → 1.17.x}`).  
- ⏸️ `guava:18.0` and `commons-io:2.4` **deliberately left unchanged** — both compile and pass on Java 17, and every API in use (`RateLimiter`, `Files.hash`, `MediaType`, `FileUtils.ONE_MB`) is intact. Bumping them is not required for the upgrade; carried to §6 as hygiene rather than changed on a guess.  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version / detail | Role this cycle |  
| --- | --- | --- |  
| ☕ **Amazon Corretto JDK 17** | `17.0.21.1` (aarch64) | Build + test JVM for Maven — the upgrade target itself |  
| ☕ **Amazon Corretto JDK 25** | `25.0.5.1 LTS` (2026-11-17) | Container default JVM; hosted the OpenRewrite tooling run |  
| 🧰 **Apache Maven** | `3.9.16` | Build driver (`clean verify`, `dependency:tree`) |  
| 🤖 **OpenRewrite rewrite-maven-plugin** | `6.42.0` | Automated pass; recipe `com.amazonaws.java.migrate.UpgradeToJava17` |  
| 🧠 **Claude CLI (Claude Code)** | `2.1.335`, model **`global.anthropic.claude-opus-5`** (Opus 5) | Framework migration, build-green loop, defect root-cause, this report |  
| 🧪 **Spock + Groovy** | Spock `2.3-groovy-4.0`, Groovy `4.0.28` | The 12-case specification, running for the first time |  
| 📖 **Migration knowledge base** | docs 11, 21, 25 | Target selection (Java 17 + javax → Boot 2.7 / Spring 5.3) and the Groovy 4.0 floor |  
  
### 🤖 What OpenRewrite actually applied  
- ✅ **`pom.xml`** — via `UseMavenCompilerPluginReleaseConfiguration` (source/target 1.8 → `<release>17</release>`), `UpdateMavenProjectPropertyJavaVersion` (`java.version` → 17), `UpgradePluginVersion` (compiler plugin → 3.16.0), and `UpgradeDependencyVersion` (commons-codec → 1.17.x).  
- ✅ **`src/main/java/.../MainApplication.java`** — via `PrimitiveWrapperClassConstructorToValueOf`.  
- ❌ **No Spring, `javax`→`jakarta`, or Jakarta EE recipe ran.** Confirmed from `SourcesFileResults.csv`: the 13 distinct recipes that changed anything are all `UpgradeToJava*` / `UpgradeBuildToJava*` / `UpgradePluginsForJava*` / `UpgradeJavaVersion` / Maven property-and-plugin rules, plus `PrimitiveWrapperClassConstructorToValueOf` and `UpgradeDependencyVersion`.  
- ⏱️ OpenRewrite self-reported: `Estimate time saved: 40m`, `BUILD SUCCESS` in 32.9 s.  
  
---  
  
## 4. 💻 Code Changes  
  
Four files changed in total. **No business logic was modified.**  
  
### 📄 `pom.xml` — rewritten dependency and plugin set  
- As detailed in §2: parent bump, nine `spring-*` pins removed, duplicate `spring-test` removed, `cglib-nodep` dropped, HTTP milestone repo removed, stale `spring.version` property dropped, Groovy/Spock modernised, three plugins added.  
- ⚠️ **Non-obvious trap worth recording:** the Groovy version property must **not** be named `groovy.version`. That property drives Boot 2.7's `org.codehaus.groovy:groovy-bom` import, so setting it to a 4.x value fails the build outright with `Non-resolvable import POM: org.codehaus.groovy:groovy-bom:4.0.28` (Groovy 4 moved to `org.apache.groovy`). It is named `groovy4.version` here, with an explanatory comment.  
  
### 📄 `src/main/java/.../MainApplication.java`  
- 🔧 `new Integer("1234")` → `Integer.valueOf("1234")` — the sole OpenRewrite source change (the deprecated-for-removal boxing constructor).  
  
### 📄 `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
- 🔧 **Spring 5 changed the ETag hook signature**, so the old `@Override` no longer compiled: `generateETagHeaderValue(byte[])` → `generateETagHeaderValue(InputStream, boolean isWeak)`. Retargeted to the new (still `protected`) signature, keeping SHA-512 hashing and now honouring the `isWeak` flag with the standard `W/` prefix.  
  
### 📄 `src/test/java/.../FileExamples.java` — the defect fix  
- 🔧 Fixture UUIDs: `UUID.randomUUID()` → fixed `UUID.fromString(...)` values, with an in-file comment explaining why they must not be random.  
  
#### 🐛 Root cause: Groovy compile-time constant folding (11 of 12 specs failed with 404)  
- 🔎 Once the suite actually ran, 11 of 12 specs failed with a uniform **404**, even though trace logging showed the handler mapping correctly and the stub being invoked with exactly the UUID from the request URL — yet returning `Optional.empty()`.  
- 🧬 A probe in `FileExamples.<clinit>` showed the class **initialized twice, in two different classloaders**, yielding two different values for the same `static final` field. The stack trace named the culprit — the Groovy compiler itself:  
  
```  
at com.nurkiewicz.download.FileExamples.<clinit>  
at java.base/java.lang.reflect.Field.get  
at org.apache.groovy.ast.tools.ExpressionUtils.transformInlineConstants     <-- Groovy compiler  
at org.apache.groovy.ast.tools.ExpressionUtils.transformBinaryConstantExpression  
```  
  
- 💡 **Mechanism:** Groovy constant-folds `static final` fields in constant expressions. Compiling `private static final String TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'` makes the compiler load `FileExamples`, run its static initializer, reflectively read the UUID, and bake that **build-time** random value into the spec as a string literal. At runtime the class re-initializes with a *different* UUID, so the comparison could never match. The symptom (uniform 404) points nowhere near the cause (a compile-time optimisation in a test fixture).  
- ✅ **Proof of fix**, read back from the compiled class file: `/download/00000000-0000-0000-0000-000000000001/file.txt` — exactly matching `TXT_FILE_UUID`.  
- 🛡️ All 12 specs then passed **on their original assertions**. **No test was deleted, disabled, skipped or weakened**, and the `.groovy` spec file was never modified.  
  
### ✅ Verification evidence  
| Check | Result |  
| --- | --- |  
| `mvn clean verify` | ✅ `BUILD SUCCESS` — 0 compilation errors, 0 warnings |  
| Tests | ✅ `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0` (baseline executed **0**) |  
| Bytecode | ✅ `release 17`, major version 61 |  
| Effective Spring Framework | ⚠️ **5.3.31** across all 9 artifacts — via `dependency:tree` only, **no gate line** |  
| Namespace | ✅ `javax` — Tomcat embed 9.0.83, zero `jakarta.*` source imports |  
| Artifact | ✅ Executable Boot jar, 36 nested libraries |  
| Bean validation | ✅ N/A — no `hibernate-validator` / `validation-api` on the classpath |  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
| Work item | Manual estimate | How it was handled |  
| --- | --- | --- |  
| 🤖 Java 17 POM mechanics (`release`, `java.version`, plugin bumps, deprecated boxing constructor) | ~0.5–1 h | **OpenRewrite** (self-reported `40m`) |  
| 🧠 Boot 1.2.3 → 2.7.18 landing + stripping 9 Spring pins + duplicate/stale declarations | 4–8 h | Agent |  
| 🧠 Groovy 2.4 → 4.0 + Spock 1.0 → 2.3 toolchain, `gmavenplus` wiring, Surefire include | 3–5 h | Agent |  
| 🧠 Diagnosing the Groovy constant-folding 404 | 4–8 h | Agent |  
| 🧠 Spring 5 `ShallowEtagHeaderFilter` signature break | 0.5–1 h | Agent |  
| 🧠 Executable-jar regression (`repackage` no longer auto-bound) | 1–2 h | Agent |  
| 🧠 Dependency/namespace reconciliation + javax verification | 1–2 h | Agent |  
| **Total** | **≈ 14–27 h (2–3.5 engineer-days)** | **≈ 20 min wall-clock** |  
  
- 📊 **Net saving: roughly 2–3.5 engineer-days**, of which OpenRewrite accounts for ~40 minutes and the agent for the remainder.  
- 💡 Note the asymmetry: OpenRewrite's credit covers only mechanical Java-17 syntax and version bumps across **2 files**. The bulk of the value came from the framework migration and especially the constant-folding diagnosis — a failure mode that routinely consumes a full day manually, because a uniform 404 gives no hint that a *test-fixture compile-time optimisation* is to blame.  
- ⚠️ **Caveat:** these are avoided-effort estimates for work already done. They exclude the human validation in §6, which is not yet complete.  
  
---  
  
## 6. 🚀 Next Steps  
  
### 🔐 Critical — Spring upgrade provenance (read first)  
- ⚠️ **Record the Spring result as incomplete from the pipeline's perspective.** The automated Spring upgrade **never executed**; there is no gate line and no Spring recipe in the data tables. The green build and the uniform 5.3.31 resolution come from **agent hand-edits only**. Do not treat this as a gate-verified Spring upgrade.  
- ▶️ **Action: re-run with `springBootTargetVersion=2.7`.** This is the single highest-value fix and it is **pipeline configuration, not code** — unfixable from inside the repository. Confirmed `none` three independent ways this cycle: the environment (`SPRING_BOOT_TARGET_VERSION=none`), `/data/configuration.json` (`"springBootTargetVersion":"none"`), and the log line. Until it is set, every iteration restarts from Boot 1.2.3 (now the 4th consecutive cycle) and the Spring outcome keeps resting on agent-run dependency resolution.  
- ▶️ **Action: set `ENABLE_RUNTIME_VALIDATION=true`** — confirmed genuinely unset (the variable does not exist in the environment) for a **5th consecutive iteration**, and no `runtime-validation.log` was produced, so the smoke-start gate never executed. The build now produces a launchable Boot jar, so the gate finally has something to start. *(Substitute evidence meanwhile: all 12 specs boot the full `@SpringBootApplication` context — component scan, auto-configuration and actuator — through `MockMvc` against the real `DispatcherServlet`.)*  
  
### 🔍 Validation before merge (needs a human)  
- 🌐 **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and `/download/{uuid}/{filename}`, plus `/actuator/health`. Specifically confirm throttled streaming (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) behaves under real Tomcat 9 rather than MockMvc. Not performable here — no deployed instance, and executing the jar is out of scope.  
- 📉 **Confirm the actuator surface with the service owner.** Only `/actuator/health` is exposed now, versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`. Verified this cycle: no `application.properties`/`application.yml` exists anywhere, and the only actuator reference in the entire tree is the starter coordinate at `pom.xml:81`. **Decision taken:** keep Boot 2.7's secure-by-default exposure rather than re-opening `/env`, `/beans` and `/threaddump` on a guess. If something does depend on the old paths, re-expose explicitly via `management.endpoints.web.exposure.include` rather than reverting.  
- 🧬 **Review the fixed UUIDs in `FileExamples`.** Correct and necessary, but a reviewer unfamiliar with Groovy's compile-time constant folding will read `UUID.fromString(...)` as an arbitrary change. The in-file comment explains why; §4 has the bytecode proof.  
  
### 🧹 Improvement recommendations (optional; deliberately not changed)  
- 🔼 **Bump `guava:18.0` (2014) and `commons-io:2.4` (2012)** as a separate, independently testable change. Both still build and pass on Java 17, so they were left alone to keep this diff minimal, but both are old enough to carry known CVEs (e.g. CVE-2021-29425 for commons-io). When bumping Guava, note `com.google.common.io.Files.hash` (used by `FileSystemPointer`) is deprecated — prefer `Files.asByteSource(file).hash(...)`.  
- 🔒 **Do not "clean up" `commons-codec:1.17.2`** by removing its explicit version — it is pinned deliberately above the Boot 2.7 BOM's 1.15, and removing the pin silently downgrades it.  
- 🧊 **`Sha512ShallowEtagHeaderFilter` is unreferenced** — registered nowhere and exercised by no test. It now compiles and behaves correctly against the Spring 5.3 API, but if it is genuinely dead it could be deleted; that is a product decision, not an upgrade one.  
- 🧱 **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing, flagged in its own javadoc) — replace with the real storage implementation before production use.  
- 🧼 **Minor pre-existing items left untouched as out of scope:** an unused local in `MainApplication.main` (`Integer temp = …`), and `logback.xml` nesting `<appender>` directly inside `<root>` instead of using `<appender-ref>` (non-fatal; the build is warning-free).  
- 🧭 **Consider Boot 3.x as a *separate* future iteration** once this 2.7 landing is merged and verified. It requires a full `javax` → `jakarta` migration plus Spring Framework 6 API changes, and should not be bundled with a Java-version upgrade.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 24 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 9.029828  
