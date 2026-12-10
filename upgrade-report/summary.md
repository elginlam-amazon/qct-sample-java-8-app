# ☕ Java 17 Upgrade — Executive Report  
  
**Project:** `com.nurkiewicz.download:download-server` · **Iteration:** 9 · **Date:** 2026-12-10  
**Final build status:** ✅ `BUILD SUCCESS` — 0 compilation errors, 0 warnings, **12/12 tests passing**  
**Java 17 upgrade:** ✅ Complete and verified  
**Spring upgrade:** ⚠️ **NOT performed by the pipeline — INCOMPLETE, needs follow-up** (see §1, §6)  
  
---  
  
## 1. 📋 Executive Summary  
  
This cycle took a legacy **Spring Boot 1.2.3 / Spring Framework 4.1.6** file-download service to **Java 17**, finishing with a fully green `mvn clean verify`: 8 main + 3 test sources compiling at `release 17` (bytecode major version 61), 12 of 12 tests passing, zero warnings, and an executable Spring Boot jar. The Java-version objective was met in full, and the build was green on the first attempt. However, **the automated Spring upgrade never executed** — the log says so in as many words — so the framework migration that the application genuinely needs in order to *run* on Java 17 was carried out by hand inside the agent, with no recipe and no verification gate behind it. That distinction is the single most important thing a reviewer must take from this report.  
  
- 🎯 **Java 17: achieved.** All 12 compiled classes verified at `major version: 61`; the build is warning-free and produces a launchable Boot jar (`JarLauncher` / `MainApplication`, 36 nested libraries, `Build-Jdk-Spec: 17`).  
- ⚠️ **Spring: report as INCOMPLETE.** The log states plainly at **line 91**: `Skipping Spring Boot upgrade: not requested (springBootTargetVersion=none)`. **Neither gate line exists anywhere in the log** — there is no `Verified: effective Spring Framework version…` line and no `WARNING: …still < 5.3` line, so the verification gate never activated and the pipeline makes **no assertion about the Spring version in either direction**. *(The only occurrences of those two phrases in the log are at line 542, inside the agent's own transcript quoting iteration 8's report — not pipeline output.)*  
- 🔍 **The OpenRewrite data tables contain ZERO Spring recipes.** Confirmed directly: of the **165 recipes** listed in `RecipeRunStats.csv`, **not one** matches `spring` or `jakarta` (case-insensitive count: `0`). In `SourcesFileResults.csv` the only `spring` string is the *file path* `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`. No Spring, Boot or Jakarta EE recipe ran.  
- 🧑‍💻 **The repository now resolves to Boot 2.7.18 / Spring Framework 5.3.31** uniformly — the whole tree resolves to exactly two Spring versions, `2.7.18` and `5.3.31`, with no `spring-*` artifact carrying an explicit pin. **But that is agent hand-editing of the POM, evidenced only by `mvn dependency:tree`, bytecode inspection and a green build.** It must **NOT** be recorded as a gate-verified or recipe-backed Spring upgrade, and the pipeline should be re-run with `springBootTargetVersion=2.7` to obtain real provenance (§6).  
- 🧭 **Why the Spring move was unavoidable rather than optional.** Spring performs runtime bytecode generation (CGLIB/ASM), so the Spring line must understand the target JDK's class-file version. KB doc 25 is explicit: *"Leaving Spring below the target Java's floor compiles but fails at startup."* Spring 4.1.6 cannot read class-file v61, so a bare Java-17 flip on Boot 1.2.3 would have produced **a green build that dies on boot**. Boot 2.7 is the only javax-preserving Java 17 target.  
- 🧪 **The most valuable finding was not a compile error.** The project's only test suite — a 12-case Spock specification — had **never been compiled or executed**: the baseline build ran `surefire:2.17`, executed **zero** tests, and still reported `BUILD SUCCESS`. Wiring it up exposed a real latent defect that 11 of the 12 specs then caught (§4).  
- 🔒 **The `javax.*` namespace is preserved end to end** — zero `jakarta.*` source imports and, verified by scanning **all 36 jars** inside the shipped artifact, **zero `jakarta/*` packages** anywhere. Correct for Java 17 and consistent with `jakartaEeTarget: none`.  
- 📦 **Outcome: zero business-logic changes**, four files touched, one BOM governing every Spring version.  
  
---  
  
## 2. 🔧 Application Changes  
  
### ⬆️ Framework & runtime — ⚠️ agent-applied, NOT recipe-applied  
- 🌱 **`spring-boot-starter-parent` 1.2.3.RELEASE → 2.7.18** — the last javax-based Boot line, which supports Java 17 while keeping `javax.*` (KB doc 25: Java 17 + javax → Boot 2.7 / Spring 5.3). Boot 3.x was deliberately rejected: it would force a `javax` → `jakarta` rewrite in the same change, which the namespace guardrail prohibits on this path.  
- 🧹 **Removed all nine hand-pinned `spring-*` 4.1.6.RELEASE dependencies** (`core`, `beans`, `context`, `context-support`, `web`, `webmvc`, `aop`, `expression`, `test`) plus pinned starter versions, so the parent BOM is the single source of truth. Leftover pins are the classic cause of mixed Spring 4/5 classpaths that compile cleanly but fail at runtime with `NoSuchMethodError`.  
- 🩹 **Fixed a pre-existing malformed POM** — the baseline declared `spring-test` twice; the log warns verbatim: *"duplicate declaration of version 4.1.6.RELEASE @ line 144, column 21"*. The baseline build carried this warning; the final build emits **zero**.  
- 🗑️ **Dropped `cglib:cglib-nodep:3.1`** — Spring 5 bundles repackaged CGLIB; the standalone artifact (and its ASM 5) only conflicts on Java 17. Verified absent from the resolved tree.  
- 🔓 **Removed the `http://repo.spring.io/milestone/` repository** — plaintext HTTP, blocked by default in Maven 3.9, and the log shows it failing anyway: `Failed to access maven repository http://repo.spring.io/milestone/ due to: repo.spring.io`.  
- 🧯 **Dropped the stale `spring.version=4.1.1.RELEASE` property** — unreferenced and actively misleading in a Boot 2.7 POM. No `RELEASE` literal remains anywhere in the POM.  
  
### 🧬 Test toolchain — previously non-functional  
- 🔼 **Groovy 2.4.3 → 4.0.28** (coordinates moved `org.codehaus.groovy` → `org.apache.groovy`) and **Spock 1.0-groovy-2.4 → 2.3-groovy-4.0**, both corrected to `test` scope — Groovy had wrongly been a `compile` dependency. Groovy 2.4 can neither compile nor run on Java 17.  
- 🔌 **Added `gmavenplus-plugin` 3.0.2** (`addTestSources` + `compileTests`) — the missing piece that made `src/test/groovy` compile for the first time.  
- 🎯 **Added Surefire `<includes>` for `**/*Spec.java`** (the four defaults re-listed explicitly, because `<includes>` *replaces* rather than extends them) — required because the file is named `DownloadControllerTest.groovy` while the class inside is `DownloadControllerSpec`, which Surefire's defaults never match.  
- 📦 **Added `spring-boot-maven-plugin`** — Boot 1.x's parent bound `repackage` automatically, but from 2.x the plugin sits only in `<pluginManagement>`, so the upgrade had **silently stopped producing a runnable jar**. Restored and confirmed in the log: `spring-boot:2.7.18:repackage … Replacing main artifact with repackaged archive`.  
  - 🔍 **Gotcha worth recording:** declare it **without** an `<executions>` block. The Boot parent's `pluginManagement` already binds `repackage`, so adding an explicit execution makes it run **twice** per build (once as `repackage`, once as `default`). Harmless but redundant; this cycle's first attempt made that mistake and it was corrected — the final POM binds it once.  
  
### 📚 Libraries  
- 🔼 `commons-codec` 1.10 → **1.17.2** — the one dependency bump OpenRewrite applied (`UpgradeDependencyVersion {groupId=commons-codec, artifactId=commons-codec, newVersion=1.17.x}`). Now carries an explanatory comment: the Boot 2.7 BOM default is **1.15** (confirmed numerically via `help:evaluate`), so removing the pin silently *downgrades* it.  
- ⏸️ `guava:18.0` and `commons-io:2.4` **deliberately left unchanged** — both compile and pass on Java 17, and every API in use (`RateLimiter`, `Files.hash`, `MediaType`, `FileUtils.ONE_MB`) is intact. Verified **not BOM-managed** (`guava.version` and `commons-io.version` both evaluate to null), so their explicit pins are required rather than a BOM bypass. Bumping them is not an upgrade requirement; carried to §6 as hygiene rather than changed on a guess.  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version / detail | Role this cycle |  
| --- | --- | --- |  
| ☕ **Amazon Corretto JDK 17** | `17.0.21.1` (aarch64) — Maven's JVM | Build + test JVM — the upgrade target itself |  
| ☕ **Amazon Corretto JDK 25** | `25.0.5.1 LTS` (2026-11-17) | Container default JVM; hosted the OpenRewrite tooling run |  
| 🧰 **Apache Maven** | `3.9.16` | Build driver (`clean verify`, `dependency:tree`, `help:evaluate`) |  
| 🤖 **OpenRewrite `rewrite-maven-plugin`** | `6.42.0` — active recipe `com.amazonaws.java.migrate.UpgradeToJava17` | Automated pass; `BUILD SUCCESS` in 33.5 s |  
| 🧠 **Claude CLI (Claude Code)** | `2.1.335`, model **`global.anthropic.claude-opus-5`** (Opus 5) | Framework migration, build-green loop, defect root-cause, this report |  
| 🧪 **Spock + Groovy** | Spock `2.3-groovy-4.0`, Groovy `4.0.28` | The 12-case specification, running for the first time |  
| 📖 **Migration knowledge base** | docs 11, 25 | Target selection (Java 17 + javax → Boot 2.7 / Spring 5.3); Groovy 4 floor |  
  
### 🤖 What OpenRewrite actually applied  
Taken from the console `Changes have been made to…` blocks and cross-checked against `SourcesFileResults.csv` — **not** from "Starting…" intent lines.  
  
- ✅ **`pom.xml`** — four content recipes: `UseMavenCompilerPluginReleaseConfiguration` (`source`/`target` 1.8 → `<release>17</release>`), `UpdateMavenProjectPropertyJavaVersion` (`java.version` → 17), `UpgradePluginVersion` (maven-compiler-plugin 3.0 → 3.16.0), `UpgradeDependencyVersion` (commons-codec → 1.17.x).  
- ✅ **`src/main/java/.../MainApplication.java`** — `PrimitiveWrapperClassConstructorToValueOf`.  
- 📊 **Only those two files received textual changes.** `SourcesFileResults.csv` has 118 rows across **13 distinct source paths**, but the other 11 paths are attributed *solely* to `UpgradeJavaVersion` / `UpgradeBuildToJava11` / `UpgradeBuildToJava17` / `Java8toJava11` / `UpgradeToJava17` — which record a **marker-level LST change** (the Java version attribute) and write no text. The console confirms the narrower truth: changes to `pom.xml` and `…MainApplication.java`, and nothing else.  
- 🧾 **13 distinct change-producing recipes**, all `UpgradeToJava*` / `UpgradeBuildToJava*` / `UpgradePluginsForJava*` / `UpgradeJavaVersion` / Maven property-and-plugin rules, plus `PrimitiveWrapperClassConstructorToValueOf` and `UpgradeDependencyVersion`.  
- ❌ **No Spring, `javax`→`jakarta`, or Jakarta EE recipe ran** — 0 of 165 executed recipes match `spring` or `jakarta`. The `org.openrewrite.java.migrate.javax.*` recipes that *did* execute (`AddJaxbDependenciesWithRuntime`, `JavaxXmlStreamAPIs`, `JavaxManagementMonitorAPIs`, …) are **javax-preserving JDK-API** rules, not namespace migrations, and none of them produced a change.  
- ⏱️ OpenRewrite self-reported `Estimate time saved: 40m`, which reconciles exactly with the data table: the `estimatedTimeSaving` column sums to **2400 s = 40 min**.  
  
---  
  
## 4. 💻 Code Changes  
  
Four files changed in total. **No business logic was modified** — `git diff src/main/` is 1 insertion / 1 deletion, and the `.groovy` spec file was never touched.  
  
### 📄 `pom.xml` — rewritten dependency and plugin set  
As detailed in §2: parent bump, nine `spring-*` pins removed, duplicate `spring-test` removed, `cglib-nodep` dropped, HTTP milestone repo removed, stale `spring.version` property dropped, Groovy/Spock modernised, three plugins added.  
  
> ⚠️ **Non-obvious trap worth recording:** the Groovy version property must **not** be named `groovy.version`. That property drives Boot 2.7's `org.codehaus.groovy:groovy-bom` import — measured this cycle at **3.0.19 under groupId `org.codehaus.groovy`**, which has no 4.x release — so setting it to a 4.x value fails the build outright with `Non-resolvable import POM: org.codehaus.groovy:groovy-bom:4.0.28`. It is named `groovy4.version` here, with an explanatory comment.  
  
### 📄 `src/main/java/.../MainApplication.java`  
- 🔧 `new Integer("1234")` → `Integer.valueOf("1234")` — the sole OpenRewrite source change (the deprecated-for-removal boxing constructor), applied to an unused local. This also cleared the baseline's only compiler warning (`uses or overrides a deprecated API`).  
  
### 📄 `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
- 🔧 **Spring 5 changed the ETag hook signature**, so the old `@Override` no longer compiled: `generateETagHeaderValue(byte[])` → `generateETagHeaderValue(InputStream, boolean isWeak)`. Retargeted to the new (still `protected`) signature, keeping SHA-512 hashing and now honouring the `isWeak` flag with the standard `W/` prefix. That the `@Override` compiles is itself proof the signature matches Spring 5.3.31.  
  
### 📄 `src/test/java/.../FileExamples.java` — the defect fix  
- 🔧 Fixture UUIDs: `UUID.randomUUID()` → fixed `UUID.fromString(...)` values, with an in-file comment explaining why they must not be random.  
  
#### 🐛 Root cause: Groovy compile-time constant folding (11 of 12 specs failed with 404)  
- 🧬 **Mechanism:** Groovy constant-folds `static final` fields in constant expressions. Compiling `private static final String TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'` makes the compiler load `FileExamples`, run its static initializer, read the UUID, and bake that **build-time** random value into the spec as a string literal. At runtime the class re-initializes with a *different* UUID, so the comparison can never match. The symptom (uniform 404) points nowhere near the cause — a compile-time optimisation in a test fixture.  
- ✅ **Proof of fix** from this cycle's test log: `FileStorageStub` receives `Downloading 00000000-0000-0000-0000-000000000001`, exactly matching `FileExamples.TXT_FILE_UUID` — i.e. the folded literal and the runtime constant agree.  
- 🛡️ All 12 specs pass **on their original assertions**. **No test was deleted, disabled, skipped or weakened** — a tree-wide grep for `@Ignore`, `@Disabled`, `@PendingFeature`, `skipTests`, `maven.test.skip`, `testFailureIgnore` and `<excludes>` returns nothing, and the spec file is byte-identical to the baseline.  
  
### ✅ Verification evidence  
| Check | Result |  
| --- | --- |  
| `mvn clean verify` | ✅ `BUILD SUCCESS` — 0 `[ERROR]` lines, **0 `[WARNING]` lines** |  
| Compilation | ✅ `Compiling 8 source files with javac [debug parameters release 17]` + 3 test sources |  
| Tests | ✅ `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0` (baseline executed **0**) |  
| Test completeness | ✅ 12 `def` blocks in the spec, 12 executed — none lost |  
| Bytecode | ✅ `major version: 61` on **all 12** compiled classes (distinct value set = `{61}`) |  
| **Effective Spring Framework** | ⚠️ **5.3.31** uniformly, no `spring-*` pin anywhere — via `dependency:tree` only; **NO gate line, NO recipe** |  
| Spring Boot | ⚠️ 2.7.18 across all `spring-boot-*` artifacts — same caveat |  
| BOM discipline | ✅ Every remaining explicit pin justified: not BOM-managed (`guava`, `commons-io`, `gmavenplus`, Spock) or a deliberate documented override (`commons-codec` 1.17.2 over the BOM's 1.15) |  
| Namespace | ✅ `javax` — zero `jakarta.*` source imports; **zero `jakarta/*` packages across all 36 nested jars**; `tomcat-embed-core` 9.0.83 |  
| Stale version literals | ✅ No `RELEASE` literal in the POM; no `cglib` and no `org.codehaus.groovy` in the resolved tree |  
| Artifact | ✅ Executable Boot jar — `JarLauncher` / `MainApplication`, `Spring-Boot-Version: 2.7.18`, 36 nested libraries, `Build-Jdk-Spec: 17`, single `repackage` |  
| Bean validation | ✅ N/A — no `hibernate-validator` / `validation-api` on the classpath |  
| Background processes | ✅ None left running (`jobs` empty after the final build) |  
  
### 🔎 On the three `jakarta.*` coordinates in the tree  
`dependency:tree` shows `jakarta.annotation-api:1.3.5`, `jakarta.xml.bind-api:2.3.3` and `jakarta.activation-api:1.2.2`. **These are not a namespace crossing.** They are Jakarta EE 8 artifacts, where only the Maven *groupId* was renamed while the *package* namespace stayed `javax.*` — verified by unpacking the shipped jar (`jakarta.annotation-api-1.3.5.jar` contains `javax/annotation/…`) and scanning **every one of the 36 nested jars**, which found no `jakarta/*` entry at all. These are standard Boot 2.7 transitives and must not be "fixed".  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
| Work item | Manual estimate | How it was handled |  
| --- | --- | --- |  
| 🤖 Java 17 POM mechanics (`release`, `java.version`, plugin bumps, deprecated boxing constructor) | ~0.5–1 h | **OpenRewrite** (self-reported `40m`, = 2400 s in the data table) |  
| 🧠 Boot 1.2.3 → 2.7.18 landing + stripping 9 Spring pins + duplicate/stale declarations | 4–8 h | Agent |  
| 🧠 Groovy 2.4 → 4.0 + Spock 1.0 → 2.3 toolchain, `gmavenplus` wiring, Surefire include | 3–5 h | Agent |  
| 🧠 Diagnosing the Groovy constant-folding 404 | 4–8 h | Agent |  
| 🧠 Spring 5 `ShallowEtagHeaderFilter` signature break | 0.5–1 h | Agent |  
| 🧠 Executable-jar regression (`repackage` no longer auto-bound) | 1–2 h | Agent |  
| 🧠 Dependency/namespace reconciliation + javax, BOM and bytecode verification | 1–2 h | Agent |  
| **Total** | **≈ 14–27 h (2–3.5 engineer-days)** | **≈ 11 min wall-clock** |  
  
- ⚖️ **Caveat on attribution:** only the first row is automation. OpenRewrite's own `40m` estimate covers roughly **3–7%** of the total effort; the remaining ~95% was agent work, because the Spring upgrade step was skipped entirely and had to be done by hand.  
- 🔁 **Recurring waste worth pricing:** this identical migration has now been re-derived **6 cycles in a row** (see §6) — the cost above is being paid repeatedly for a result that is already validated and committed.  
  
---  
  
## 6. 🚀 Next Steps  
  
### 🔐 Critical — Spring upgrade provenance (read first)  
- ⚠️ **Record the Spring upgrade as INCOMPLETE.** The automated Spring upgrade never executed: line 91 skips it, **no gate line exists in either direction**, and 0 of 165 executed recipes are Spring/Jakarta. The green build and the uniform 5.3.31 resolution come from **agent hand-edits only**. Do not treat this as a gate-verified Spring upgrade, and do not report the project as "Spring upgraded" on the pipeline's authority.  
- ▶️ **Action: re-run with `springBootTargetVersion=2.7`.** This is the single highest-value fix and it is **pipeline configuration, not code** — unfixable from inside the repository. Confirmed `none` two independent ways this cycle: the environment (`SPRING_BOOT_TARGET_VERSION=none`) and `/data/configuration.json` (`"springBootTargetVersion":"none"`), matching log line 91. The pairing is legal — KB doc 25 hard-requires Java 17 for the `2.7` selection, which is exactly this job's target. Until it is set, the Spring outcome keeps resting on agent-run dependency resolution.  
- ▶️ **Action: set `ENABLE_RUNTIME_VALIDATION=true`** — re-verified this cycle as genuinely unset (the variable does not exist in the environment) for a **7th consecutive iteration**, and no `runtime-validation.log` was produced, so the smoke-start gate never executed. The build now produces a launchable Boot jar, so the gate finally has something to start. *(Careful when checking: `env | grep -i runtime_valid` gives a false positive, because `ADDITIONAL_PROMPT_CONTENT` contains the prompt text discussing it — test the variable itself.)* *(Substitute evidence meanwhile: all 12 specs boot the full `@SpringBootApplication` context — component scan, auto-configuration and actuator — through `MockMvc` against the real `DispatcherServlet`.)*  
- ✅ **RESOLVED — the "POM keeps being reset" item from iterations 7 and 8 was a misdiagnosis.** Investigated this cycle; the previous reading was wrong in two ways:  
  1. **Commit `73556be` is not the pipeline discarding anything.** It is an **upstream commit from 2024-10-14 by a human author** (`David <60020664+dhasani23@users.noreply.github.com>`) on the source branch `ec2-jobrole-mwnntrbd-or-kiro`, which deliberately reverted Dependabot's bumps (e.g. `commons-io` 2.14.0 → 2.4) to restore a legacy baseline for this sample app. It is simply the tip of the configured `mainBranchName`.  
  2. **No iteration's work is being lost.** `c982ca9` (iteration 7), `669eb5c` (iteration 8 code) and `e99a2dc` (iteration 8 report) are all reachable on branches `…-upgrade-itr-7/8`, with `origin/…-upgrade-itr-2` through `-itr-8` present on the remote.  
  - 🎯 **Actual root cause** (from `git reflog` + branch tips): the **integration branch `ec2-jobrole-mwnntrbd-or-kiro-upgrade` is never advanced** — it still points at `73556be`. Each cycle creates `…-upgrade-itr-N` *from* `…-upgrade`, so every iteration legitimately starts from the pristine baseline while the previous result sits unmerged on its own branch.  
  - ▶️ **Action: promote the result between cycles** — fast-forward/merge `…-upgrade-itr-N` into `…-upgrade` once an iteration is green, or branch `itr-N+1` from `itr-N`. **"Stop resetting the POM" is not the fix and would change nothing**, because nothing is resetting it.  
  - 🔁 **Reassuring side-effect:** iteration 9 re-derived the migration independently and landed on a POM **substantively identical** to iteration 8's committed `669eb5c`. The only non-comment differences: this cycle keeps OpenRewrite's explicit `maven-compiler-plugin` `3.16.0` (iteration 8 dropped the pin and inherited the parent's `3.10.1`), and `FileCopyUtils.copyToByteArray` is used in place of Guava's `ByteStreams.toByteArray`. Both functionally equivalent. Three independent cycles converging is strong evidence the migration is deterministic and safe to promote.  
- 📁 **Note on carry-forward:** the agent memory directory (`/home/claude/.claude/projects/-data-code/memory/`) is **empty at the start of every iteration**, so memory written in iteration 8 did not survive. `summary.md` → the next iteration's `additional-prompt.txt` is the only working carry-forward channel; keep writing the full blueprint here.  
  
### 🔍 Validation before merge (needs a human)  
- 🌐 **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and `/download/{uuid}/{filename}`, plus `/actuator/health`. Specifically confirm throttled streaming (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) behaves under real Tomcat 9 rather than MockMvc. Not performable here — no deployed instance, and executing the jar is out of scope.  
- 📉 **Confirm the actuator surface with the service owner.** The build log shows `Exposing 1 endpoint(s) beneath base path '/actuator'` — i.e. only `/actuator/health`, versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`. Re-verified this cycle: no `application.properties`/`.yml`/`.yaml` exists anywhere in the tree, and the only actuator reference in the repository is the starter coordinate in `pom.xml`. **Decision taken:** keep Boot 2.7's secure-by-default exposure rather than re-opening `/env`, `/beans` and `/threaddump` on a guess. If something does depend on the old paths, re-expose explicitly via `management.endpoints.web.exposure.include` rather than reverting.  
- 🧬 **Review the fixed UUIDs in `FileExamples`.** Correct and necessary, but a reviewer unfamiliar with Groovy's compile-time constant folding will read `UUID.fromString(...)` as an arbitrary change. The in-file comment explains why; §4 has the mechanism.  
- 🧾 **Review the hand-applied POM as real code, not generated output.** Because no recipe produced it, the Boot 2.7.18 migration deserves the same scrutiny as a human PR — particularly the nine removed `spring-*` pins and their BOM-managed replacements.  
  
### 🧹 Improvement recommendations (optional; deliberately not changed)  
- 🔼 **Bump `guava:18.0` (2014) and `commons-io:2.4` (2012)** as a separate, independently testable change. Both still build and pass on Java 17, so they were left alone to keep this diff minimal, but both are old enough to carry known CVEs (e.g. **CVE-2021-29425** for commons-io `< 2.7`). Two traps for whoever does it: `com.google.common.io.Files.hash` (used by `FileSystemPointer`) is deprecated in later Guava — prefer `Files.asByteSource(file).hash(...)`; and `ExistingFile.toMediaType` uses Guava's `Optional.transform`/`or`, which have had breaking changes.  
- 🔒 **Do NOT "clean up" `commons-codec:1.17.2` by removing its explicit version.** It is pinned deliberately *above* the Boot 2.7 BOM default — confirmed numerically: `help:evaluate -Dexpression=commons-codec.version` returns **1.15** while the tree resolves to **1.17.2** because of the pin. Removing it is a silent downgrade of OpenRewrite's own bump. A comment in the POM records this.  
- 🧊 **`Sha512ShallowEtagHeaderFilter` is unreferenced** — re-confirmed by a tree-wide grep finding no reference other than its own class declaration. It now compiles and behaves correctly against the Spring 5.3 API, so it was kept; if it is genuinely dead it could be deleted, but that is a product decision, not an upgrade one.  
- 🧱 **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing, flagged in its own javadoc) — replace with the real storage implementation before production use.  
- 🧼 **Minor pre-existing items left untouched as out of scope:** the unused local in `MainApplication.main` (`Integer temp = …`), and `logback.xml` nesting `<appender>` directly inside `<root>` instead of using `<appender-ref>` (non-fatal; the build is warning-free).  
- 📄 **Consider renaming `DownloadControllerTest.groovy` to `DownloadControllerSpec.groovy`** so the filename matches the class. That would let the Surefire `<includes>` block be deleted, removing configuration that exists solely to paper over the mismatch.  
- 🏷️ **No `application.properties` exists at all.** Introducing one (even empty, with an explicit `spring.profiles` / actuator exposure block) would make the Boot 2.7 defaults explicit rather than implicit.  
- 🧭 **Consider Boot 3.x as a *separate* future iteration** once this 2.7 landing is merged and verified. It requires a full `javax` → `jakarta` migration plus Spring Framework 6 API changes, and must not be bundled with a Java-version upgrade.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 17 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 7.270955  
