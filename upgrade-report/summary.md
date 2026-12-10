# 📋 Executive Report — Java 17 Upgrade, `download-server` (Iteration 5)  
  
## 1. 🎯 Executive Summary  
  
- ✅ **Outcome: the project builds and tests green on Java 17.** `mvn clean verify` → `BUILD SUCCESS`, zero compilation errors, zero warnings, zero deprecations, `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`, plus a 23.8 MB executable Spring Boot jar.  
- 🤖 **Two-stage pipeline.** OpenRewrite 6.42.0 ran the AWS `UpgradeToJava17` recipe, then Claude CLI (Opus 5) completed the upgrade and drove the build to green.  
- 📉 **The automated stage was small.** Per the OpenRewrite `SourcesFileResults` data table, the recipe produced **8 real edits across just 2 files** (`pom.xml`, `MainApplication.java`). Everything else in the table is parent-recipe roll-up rows with `estimatedTimeSaving=0`.  
- ⚠️ **The Spring upgrade was NOT performed by the pipeline.** The log states plainly: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. Active recipes were `[com.amazonaws.java.migrate.UpgradeToJava17]` only. **No `Verified: effective Spring Framework version…` line and no `WARNING: …still < 5.3` line exist in the log — the verification gate never executed.** See §6; this is the headline follow-up.  
- 🧱 **The repository arrived on pre-upgrade Spring.** Commit `73556be reset pom.xml to original version` put the POM back on Spring Boot **1.2.3.RELEASE** / Spring **4.1.6.RELEASE**, so iteration 4's Spring work was absent and had to be redone from scratch inside this cycle.  
- 🧪 **Test execution went from zero to twelve.** The toolkit's own `test-inventory/before.json` reads `{"files":0,"tests":[]}`, and the baseline build's `surefire:2.17:test` emitted no `Tests run` line at all. The Groovy/Spock suite was **not executing before this upgrade**; 12 specs now run and pass.  
- 🔒 **`javax.*` namespace preserved throughout.** No `javax→jakarta` rewrite was performed, and none is required on this track.  
  
## 2. 🔧 Application Changes  
  
- 📦 **Spring Boot parent `1.2.3.RELEASE` → `2.7.18`** — the last javax-namespace Boot line that supports Java 17. Chosen over Boot 3.x deliberately: 3.x would add a full `javax→jakarta` rename plus Spring Framework 6 and Hibernate breakage in the same change.  
- 🗑️ **Removed nine hand-pinned `spring-*` 4.1.6.RELEASE dependencies** (`spring-core`, `-beans`, `-context`, `-context-support`, `-web`, `-webmvc`, `-aop`, `-expression`, `-test`). All are supplied transitively by the starters; leaving 4.1.x pinned under a 2.7 parent is the classic mixed-classpath `NoSuchMethodError` that fails at runtime, not compile time.  
- 🧹 **Fixed a malformed POM the baseline build was already warning about** — `spring-test` was declared twice (`duplicate declaration of version 4.1.6.RELEASE @ line 144`).  
- ⚙️ **De-pinned versions** from `spring-boot-starter-*` entries and `maven-compiler-plugin` so they inherit the Boot BOM. The recipe had written `maven-compiler-plugin:3.16.0`, which does not exist; the parent-managed 3.10.1 is used instead, retaining `<release>17</release>`.  
- ❌ **Dropped dead/conflicting dependencies:** `cglib:cglib-nodep:3.1` (Spring has bundled repackaged CGLIB since 3.2) and `commons-codec` (grep-verified unused — the recipe had bumped a dependency no code referenced).  
- 🧼 **Removed cruft:** the dangling `spring.version` property and the `http://repo.spring.io/milestone/` repository (plain HTTP, blocked by Maven 3.8+; the log shows it failing: `Failed to access maven repository http://repo.spring.io/milestone/`).  
- ⬆️ **Third-party bumps:** `commons-io` 2.4 → 2.16.1, `guava` 18.0 → 33.2.1-jre.  
- 🧬 **Groovy/Spock test stack rebuilt as a unit** — Spock `1.0-groovy-2.4` cannot run on Java 17. Four coupled changes: modular `org.codehaus.groovy:groovy` (BOM-managed 3.0.19) replacing `groovy-all:2.4.3`; `spock-core` + `spock-spring` → `2.3-groovy-3.0` behind one `${spock.version}` property; added `gmavenplus-plugin:3.0.2`; declared `maven-surefire-plugin` with an explicit `**/*Spec.java` include.  
- 🚀 **Added `spring-boot-maven-plugin`** — Boot 2.x's parent only *manages* it, so `repackage` silently never ran and the build emitted a non-executable 14 KB jar. Now a proper 23.8 MB boot jar with `Start-Class: com.nurkiewicz.download.MainApplication`.  
- 🚫 **No business logic was changed.** No test was deleted, disabled, skipped, or weakened; `DownloadControllerTest.groovy` was not modified at all.  
  
## 3. 🛠️ Tools Used  
  
- ☕ **Java SDK — Amazon Corretto.** Build JDK: **Corretto 17.0.21.1** (`/usr/lib/jvm/java-17-amazon-corretto.aarch64`), the Maven JVM and the `--release 17` target. Container default JDK on `PATH`: **Corretto 25.0.5.1 LTS** (aarch64).  
- 🏗️ **Apache Maven 3.9.16.** Replaced the baseline's ancient plugin set (`compiler:3.0`, `surefire:2.17`, `resources:2.6`, `jar:2.5`) with BOM-managed current versions.  
- 🔁 **OpenRewrite `rewrite-maven-plugin:6.42.0`** — active recipe `com.amazonaws.java.migrate.UpgradeToJava17` (AWS-packaged). Leaf recipes that actually produced edits: `UseMavenCompilerPluginReleaseConfiguration`, `UpdateMavenProjectPropertyJavaVersion` (×3), `UpgradePluginVersion` (×2), `UpgradeDependencyVersion` (commons-codec), `PrimitiveWrapperClassConstructorToValueOf`. Self-reported **"Estimate time saved: 40m"**.  
- 🧠 **Claude CLI 2.1.335 (Claude Code)** — model **`global.anthropic.claude-opus-5`** (Opus 5, via Bedrock). Engine `OPENREWRITE_WITH_CLAUDE_CLI`. Completed the Spring/Groovy upgrade the recipe did not cover, diagnosed the test failures, and drove the build to zero errors.  
- 📚 **Migration knowledge base** (38 domain docs) consulted for the version-target decision — doc 25 fixes Java 17 + javax → Boot 2.7 / Spring 5.3.  
- 💾 **Resource envelope:** 16 CPUs, 4 GB container limit, peak usage 1.01 GB, **0 OOM kills**. Session: 7 turns, ~19 min wall clock, $5.70.  
- 🎓 **5 toolkit "learnings" pre-applied**, all pointing at the Boot 2.7 landing spot and the Groovy/Spock rebuild — and all borne out in practice.  
  
## 4. 💻 Code Changes  
  
- 🤖 **`MainApplication.java`** *(OpenRewrite, 1 edit)* — `new Integer("1234")` → `Integer.valueOf("1234")` via `PrimitiveWrapperClassConstructorToValueOf`. The only source-code edit the recipe made in the entire project.  
- 🤖 **`pom.xml`** *(OpenRewrite, 7 edits)* — `java.version=17` property, `maven-compiler-plugin` `source`/`target` → `<release>`, plugin version bumps, `commons-codec` 1.10 → 1.17.x.  
- 🧑‍💻 **`Sha512ShallowEtagHeaderFilter.java`** *(agent — genuine compile error)* — Spring 4.3 changed `ShallowEtagHeaderFilter.generateETagHeaderValue` from `(byte[])` to `(InputStream, boolean isWeak)`, so the `@Override` no longer overrode anything. Ported to the new signature, preserving SHA-512 ETag behaviour and honouring the new `isWeak` flag (`W/` prefix).  
- 🧑‍💻 **`FileSystemPointer.java`** *(agent — deprecation introduced by the Guava bump)* — `com.google.common.io.Files.hash(File, HashFunction)` is deprecated in Guava 33 (warning at `FileSystemPointer.java:[22,41]`). Replaced with the documented `Files.asByteSource(target).hash(Hashing.sha512())`. Behaviour-identical and directly covered by the ETag spec, which asserts the exact SHA-512 hex of `download.txt`.  
- 🐛 **`FileExamples.java`** *(agent — the substantive defect)* — after the project compiled, **11 of 12 specs failed with HTTP 404**. Root cause: the **Groovy 3 compiler constant-folds `static final` fields at compile time** (`ExpressionUtils.transformInlineConstants`). Compiling the spec's `TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'` made the *compiler* reflectively read `TXT_FILE_UUID`, running `FileExamples.<clinit>` inside the compiler's own `URLClassLoader` and baking that `randomUUID()` into the spec's bytecode as a string literal. At runtime `FileStorageStub` compared against a **second, different** random UUID, so every request fell through to `orElseGet(404)`. Groovy 2.4 did not do this cross-class inlining; Groovy 3+ does. Fixed by making the two example UUIDs fixed `UUID.fromString(...)` values so compile-time and runtime agree.  
- 🧾 **Net diff:** 5 files changed — `pom.xml` (153 lines, −111/+62), 2 main sources, 2 test-support sources. The Spock spec itself is untouched.  
  
## 5. ⏱️ Time Savings Estimate  
  
- 🤖 **OpenRewrite's own figure: 40 minutes** — `8 edits × 300s`, covering only the mechanical Java-17 POM/property work. Accurate for what it did; it is not a measure of the whole upgrade.  
- 🧑‍💻 **The bulk of the effort was the non-recipe work.** Estimated manual equivalent, by task:  
  - 🔹 Boot 1.2.3 → 2.7.18 + dependency reconciliation (9 pinned `spring-*` removals, cglib, commons-codec, duplicate declaration, dead property/repo): **3–5 h** — longer if the mixed-classpath `NoSuchMethodError` is only hit at runtime.  
  - 🔹 Groovy/Spock stack rebuild (4 coupled changes): **3–6 h** — with a high risk of the silent-zero-tests trap, where the build looks green but no test runs.  
  - 🔹 Groovy 3 constant-inlining 404 defect: **4–12 h** — an obscure cross-compiler interaction; the realistic bad outcome is a day lost, or a "fix" that weakens the assertion instead.  
  - 🔹 Two API/deprecation fixes + the missing `repackage` plugin: **1–1.5 h**.  
- 📊 **Total manual equivalent: ~12–25 h (≈1.5–3 engineer-days); ~2 days typical.**  
- ⚡ **Actual elapsed: ~19 minutes** wall clock (~18 min agent time, $5.70), of which the OpenRewrite stage was 34 s.  
- 📈 **Effective saving ≈ 11–24 h (~95% reduction)** — roughly **30× OpenRewrite's self-reported 40 m**, because the recipe's scope stopped well short of a buildable, test-passing result.  
- 🎁 **Unbilled bonus:** test execution restored from **0 → 12** specs. The baseline suite was silently inert, so the pre-upgrade build offered no regression protection at all.  
  
## 6. 🚦 Next Steps  
  
### 🔍 Validation before merge  
  
- 🔐 **Re-run with `springBootTargetVersion=2.7` — highest-value action, and it is pipeline configuration, not code.** Confirmed from the log (`Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`) and the environment (`SPRING_BOOT_TARGET_VERSION=none`). Consequences: `UpgradeSpringBoot_2_7` never ran, the `Verified: effective Spring Framework version…` gate never activated, and this cycle began on a POM still entirely Boot 1.2.3 / Spring 4.1.6. **Treat the Spring upgrade as applied-but-unverified: the final state does resolve to Boot 2.7.18 / Spring Framework 5.3.31 uniformly across all nine `spring-*` artifacts (agent-verified via `mvn dependency:tree`, green `mvn clean verify`), but no pipeline assertion backs it and no recipe contributed to it.** Until this flag is set, every iteration restarts from Boot 1.2.3 and the Spring result rests on agent-run dependency resolution.  
- ▶️ **Set `ENABLE_RUNTIME_VALIDATION=true`.** Re-checked and confirmed `UNSET` for a **third** consecutive iteration, so the smoke-start gate never executed. Harness/toolkit variable, not a repository setting — unfixable from inside the codebase. The build now produces a launchable Boot jar, so the gate finally has something to start. *(Substitute evidence: all 12 specs load the full `@SpringBootApplication` context, including auto-configuration and actuator.)*  
- 🌐 **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and `/download/{uuid}/{filename}`, plus `/actuator/health`. Confirm throttled streaming (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) behaves under real Tomcat 9 rather than MockMvc. Not performable here — no deployed instance, and executing the application jar is out of scope for this stage.  
- 📉 **Confirm the actuator surface with the service owner** — still needs a human. Only `/actuator/health` is exposed now (log: *"Exposing 1 endpoint(s) beneath base path '/actuator'"*) versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`. **Checked this iteration:** no `application.properties`/`application.yml` exists and nothing in the tree references any actuator path (the only "actuator" hit is the starter coordinate in `pom.xml`), so there is no in-repo evidence of a dependent dashboard or probe. **Decision:** keep Boot 2.7's secure-by-default exposure rather than re-opening `/env`, `/beans` and `/threaddump` on a guess. If something does depend on the old paths, re-expose explicitly via `management.endpoints.web.exposure.include` rather than reverting.  
- 🧬 **Review the fixed test UUIDs** in `FileExamples`. The fix is correct and necessary, but a reviewer unfamiliar with Groovy's compile-time constant folding will read `UUID.fromString(...)` as an arbitrary change — the in-file comment explains why.  
  
### 🛠️ Improvement recommendations  
  
- 🧱 **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing, flagged in its own javadoc) — replace with the real storage implementation before production use.  
- 🕐 **`If-Modified-Since` precision.** The spec sends RFC-1123 (whole seconds) while `FileSystemPointer.modifiedAfter` compares a millisecond timestamp, but the 304 is produced earlier by Spring's own `ServletWebRequest.checkNotModified` (second precision), making the app-level comparison effectively dead code on this path. Worth tidying for HTTP correctness; left alone as pre-existing behaviour.  
- 📌 **`spock-core` resolves `junit-platform-engine` to 1.8.2**, down from the 1.9.2 it declares, because the Boot 2.7.18 `junit-bom` wins. All 12 specs pass, so the BOM-consistent set is correct; if a future Spock feature misbehaves, pin `junit-jupiter.version` to 5.9.x rather than overriding individual `junit-platform-*` artifacts.  
- 📝 **Spec filename vs class name:** `DownloadControllerTest.groovy` contains `DownloadControllerSpec`. Legal Groovy, and the reason the Surefire `<includes>` entry is mandatory. Renaming to `DownloadControllerSpec.groovy` would let defaults work — deferred to avoid churn in a test file.  
- 🔄 **Add a non-zero-test-count assertion to the pipeline.** This project's suite was silently inert before the upgrade (`before.json`: `{"files":0,"tests":[]}`) and a green build concealed it. A `Tests run > 0` gate would have caught that years ago and would protect the Surefire `<includes>` entry from regressing.  
- 🧹 **Consider committing the `.DS_Store` removal** and adding it to `.gitignore` — unrelated to the upgrade, but it is tracked in the repository root.  
- 🚀 **Boot 3 / jakarta is a separate iteration.** This cycle deliberately lands on the javax-terminal 2.7 line. Do not start the jakarta move until this is merged and verified.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 22 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 8.596912  
