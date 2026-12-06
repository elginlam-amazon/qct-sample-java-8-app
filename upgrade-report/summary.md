# 📊 Executive Report — Java 25 Version Upgrade (Iteration 75)  
  
**Module:** `com.nurkiewicz.download:download-server` · **Starting commit:** `73556be`  
**Baseline the recipes actually saw:** Spring Boot **1.2.3.RELEASE** · `source/target` **1.8** · `compiler:3.0`  
**Delivered:** JDK **25** · Spring Boot **4.0.10** · Spring Framework **7.0.11** · Jakarta EE 11  
**Outcome:** `mvn -B clean install` → ✅ **BUILD SUCCESS** · **0 compilation errors** · **0 `[WARNING]`/`[ERROR]` lines** · **12/12 tests passing**  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **The upgrade is complete and verified.** The module compiles and tests green on JDK 25 (Amazon Corretto 25.0.5.1, aarch64) against Spring Boot 4.0.10 / Spring Framework 7.0.11. **Four `clean install` runs this iteration, all `BUILD SUCCESS`** — one from a **genuinely empty local Maven repository**, so no coordinate is inherited from a warm cache.  
- 🚨 **The `pom.xml` reset recurred for the SIXTH consecutive iteration (70–75).** `iteration-75/progress.json` names `"commit": "73556bed…"` — the pre-upgrade original — so both recipes re-ran against Boot 1.2.3 and their output had again lost every dependency reconciliation. **This is a harness-loop defect; fix it at the loop, not in the module.**  
- ⚡ **Recovery replaced re-derivation, at a cost of ~2 minutes.** Iteration 74's commit `81a61e3` was reachable via `git reflog`. Its reconciled `pom.xml` and source fixes were restored **after being proven a lossless superset first**, then independently re-verified from scratch.  
- 🧑‍💻 **Zero compilation errors were encountered.** The recovered state compiled clean on the first attempt, so **no new code was authored** this iteration. The work was recovery, independent verification, and a per-item compliance audit.  
- 🤖 **Both OpenRewrite phases reported `BUILD SUCCESS`** (`code-upgrade.log:102`, `:248`) **and between them changed exactly 3 files** — `pom.xml` (twice), `MainApplication.java`, `DownloadController.java` (lines 55, 85, 169, 225). Self-reported saving **1h + 2h 32m**.  
- 🧑‍💻 **The recipes alone left a build that could neither resolve nor compile:** a Boot 4.0.10 parent still paired with Groovy 2.4, Spock 1.0, cglib 3.1, Guava 29, Commons IO 2.4 and a plain-`http://` milestone repo. Closing that gap is the backstop's entire job, and it recurs every iteration.  
- 🧪 **The highest-value outcome is verification, not the error count.** A suite that had **never executed** under the baseline `surefire:2.17` now runs **12 passing specs** — the only reason this migration can be called *verified* rather than merely *compiling*.  
  
### 1a. ⚠️ The Spring outcome, stated precisely  
  
- 🚨 **The toolkit's own Spring assertion was NEVER emitted for this run.** Grepping the **toolkit-only region** (`code-upgrade.log` lines 1–257, before the Claude CLI handoff at line 258) for `Verified: effective Spring Framework version …` **and** `WARNING: … still < 5.3` returns **no match in either direction**. The only hits anywhere in the file sit in the Claude transcript — the echoed carry-over and this report's own `Write` call. **No toolkit-verified Spring figure exists.**  
- ✅ **This is NOT an incomplete Spring upgrade.** The ≥5.3 target is reached and far exceeded — **Spring Framework 7.0.11**. Evidence is drawn from *applied* results and the data tables, never from `Starting …` intent lines:  
  
| Evidence source | What it shows |  
| --- | --- |  
| `code-upgrade.log:169–224` — inside a `Changes have been made to pom.xml by:` block | the **applied** ladder `UpgradeSpringFramework_5_0 → 5_1 → 5_2 → 5_3 → 6_0`, then `JakartaEE10 → JavaxMigrationToJakarta → JavaxServletToJakartaServlet → AddDependency` |  
| `code-upgrade.log:223–224` — applied, parameterised | `UpgradeParentVersion {spring-boot-starter-parent, newVersion=4.0.x}` · `ChangeDependency {spring-boot-starter-web → spring-boot-starter-webmvc, newVersion=4.0.x}` |  
| `SourcesFileResults.csv` (phase 2) | rows for `UpgradeSpringBoot_2_0 … 4_0` and `UpgradeSpringFramework_5_0 … 6_0` against `pom.xml`, each with a child `UpgradeDependencyVersion` / `UpgradeParentVersion` row carrying a non-zero saving |  
| `mvn dependency:list` — **cold and warm**, this iteration | `spring-core/beans/context/context-support/web/webmvc/aop/expression/test` **all 7.0.11**; parent **4.0.10** |  
  
- 📌 Treat **7.0.11 as `dependency:list` + applied-recipe evidence gathered here, not a toolkit assertion.** `progress.json` reads `post_verification: "not_started"`.  
- ℹ️ **The one toolkit NOTE that was emitted (line 254), verbatim:** *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected … must be validated/upgraded separately (Claude build-fix leg)."* Those are the 9 bare `org.springframework:*` declarations — now **all BOM-managed at 7.0.11 with no explicit versions**, so the gap the NOTE warns about is closed.  
- ℹ️ **`runtime-validation.log` (line 890) is consistent, not contradictory:** *"OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it)."* The `n/a` is the **expected** reading once every explicit Spring version is removed in favour of the Boot BOM — it is not a finding of a missing or low Spring version.  
- ⚠️ `initial_build: "success"` in `progress.json` is **misleading** — that build ran the **pre-reset, Boot-1.2.3 / Java-1.8** tree and executed **no tests**.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Phase A — 🤖 OpenRewrite, what was *actually applied*  
  
| Phase | Active recipe | Files actually changed | Non-zero-saving rows | Self-reported | Wall clock |  
| --- | --- | --- | --- | --- | --- |  
| 1 | `com.amazonaws.java.migrate.UpgradeToJava25` | `pom.xml`, `MainApplication.java` | **12 of 279** (3600 s) | **1h** | 34.6 s |  
| 2 | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` | `pom.xml`, `DownloadController.java` | **30 of 505** (8820 s) | **2h 32m** | 1 m 07 s |  
  
- 📊 **Phase 1 applied leaves (Java 25)** — `UseMavenCompilerPluginReleaseConfiguration` · `UpdateMavenProjectPropertyJavaVersion` ×5 (`java.version` → 25, once per rung of the 8→11→17→21→25 ladder) · `UpgradePluginVersion` ×2 · `UpgradeDependencyVersion` ×2 · `AddMockitoJavaAgentToMavenSurefirePlugin` (the surefire `-javaagent` byte-buddy line) · `PrimitiveWrapperClassConstructorToValueOf` (**the only source change**).  
- 📊 **Phase 2 applied leaves (Boot 4.0)** — `UpgradeParentVersion` ×15 (the `1.2.3 → 4.0.x` parent ladder) · `UpgradeDependencyVersion` ×7 · `ExcludeDependency` ×2 + `RemoveExclusion` ×2 (the JUnit 4→5 dance via `SpringBoot2JUnit4to5Migration` → `JUnit4to5Migration` → `ExcludeJUnit4UnlessUsingTestcontainers`) · `AddDependency` (`jakarta.servlet-api`) · `ChangeDependency` (`starter-web` → `starter-webmvc`) · `RemoveDuplicateDependencies` (120 s) · `NoAutowiredOnConstructor` (**the only source change**).  
- ✅ **Phase 1's Java-25 switch demonstrably took effect:** phase 2's pre-rewrite compile runs `compiler:3.16.0` (line 136), where phase 1's ran `compiler:3.0` (line 24).  
- ⚠️ **Row counts are mostly bookkeeping.** Only **42 of 784** `SourcesFileResults` rows carry a non-zero saving; the rest cover files that were *parsed*, not modified — every `src/**` row for `ExistingFile`, `FilePointer`, `FileStorage`, `ThrottlingInputStream` etc. is a zero-saving parse row. `git diff` confirms only the 3 files above changed.  
- 🧹 `RemoveDuplicateDependencies` fixed a **genuine pre-existing pom defect** — the duplicate `spring-test:4.1.6.RELEASE`, warned at line 5 (phase 1) and line 115 (phase 2). ✅ The final pom emits **no malformed-model warning**.  
- 🧭 **The namespace migration was performed by the recipe, toward jakarta** (`JavaxServletToJakartaServlet`, line 213). Spring 7 / Tomcat 11 are **jakarta-only** — there is no javax variant to stay on (§6.1).  
- 🌐 **Repository failures logged in the toolkit region:** `http://repo.spring.io/milestone/` (plain HTTP, blocked by Maven 3.9's `maven-default-http-blocker`), plus `repository.apache.org`, `oss.sonatype.org` and `central.sonatype.com` snapshot repos. The milestone repo is removed in the backstop; Boot 4.0.10 is GA on Central.  
  
### Phase B — 🧑‍💻 Claude CLI backstop  
  
| Step | Detail |  
| --- | --- |  
| 1. Read iteration 74's summary **from disk** | All 308 lines of `/data/iteration-74/summary.md`. The injected carry-over truncated mid-§6.2 again, dropping §6.3–§6.8 — five *"do not do this"* constraints |  
| 2. Locate the recovery point | `git reflog \| grep "Upgrade to Java 25"` → `81a61e3` |  
| 3. **Prove the recovery lossless BEFORE applying** | `git diff 81a61e3 -- pom.xml src/`: the two recipe-touched sources were **absent from the diff** (byte-identical), and the pom diff showed only reconciliations being *undone*. Nothing in the working tree was newer |  
| 4. Apply | `git checkout 81a61e3 -- pom.xml src/` → diff vs `81a61e3` **empty** |  
| 5. Re-verify independently | 4 builds, cold-repo resolution, 92-dep audit, 3-level namespace probe incl. `javap`, Central + CVE-endpoint probes, per-item compliance audit |  
  
---  
  
## 3. 🧰 Tools Used  
  
- ☕ **Java SDK — Amazon Corretto 25.0.5.1** (`OpenJDK 25.0.5.1+2-LTS`, aarch64), re-read from `java -version`. All compilation at `release 25`; Groovy test bytecode also targeted to 25.  
- 🤖 **OpenRewrite `rewrite-maven-plugin` 6.42.0** — two AWS-curated recipe trees:  
  - `com.amazonaws.java.migrate.UpgradeToJava25` → `OfficialUpgradeToJava25WithoutIfElseIfToSwitch` → `UpgradeToJava17` → `Java8toJava11`, `UpgradeBuildToJava21/25`, `UpgradePluginsForJava21/25`  
  - `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` → the full `2_0 → 4_0` ladder, `UpgradeSpringFramework_5_0…6_0`, `JakartaEE10`, `SpringBoot2JUnit4to5Migration`, `UpgradeApacheHttpClient_5`  
  - 📊 Data tables emitted: `SourcesFileResults`, `RecipeRunStats`, `DependenciesInUse`, `ExplainDependenciesInUse`  
  - ⚠️ Both phases logged JDK-25 `sun.misc.Unsafe::objectFieldOffset` deprecation warnings from the plugin's own Caffeine — **plugin-internal, not application code**.  
- 🧠 **Claude CLI (Claude Code) — model `global.anthropic.claude-opus-5` (Claude Opus 5)**, per `code-upgrade.log:258` `[system] init (model=global.anthropic.claude-opus-5)`. Ran the automated build-fix leg, the verification sweep and this report.  
- 🔨 **Apache Maven 3.9.x** · `maven-compiler-plugin` **3.16.0** · `surefire` **3.5.6** · `gmavenplus-plugin` **5.1.0** · `maven-dependency-plugin` (`properties` goal, for the byte-buddy agent path) · `jar` **3.4.2** · `install` **3.1.4**.  
- 🔍 **`git reflog` / `git diff` / `git checkout`** — the decisive tools again; recovered `81a61e3` and proved the recovery lossless **before** applying it.  
- 🧊 **`mvn -Dmaven.repo.local=…` + `md5sum`** — cold-repository build and cold-vs-warm resolution comparison.  
- 🔬 **`unzip` + `grep -a` + `javap -p` on the cold-resolved `spring-web-7.0.11.jar`** — read the real servlet namespace *and* the real `generateETagHeaderValue` signature from bytecode rather than from recall.  
- 🌐 **`curl -o /dev/null -w '%{http_code}'`** — re-probed Central for the Boot patch ladder and OSV/NVD for scanner reachability.  
- 🐍 **`python3 -I` + `csv` / `xml.etree`** — parsed `SourcesFileResults` **by header name** to recompute savings, and counted `org.springframework:*` declarations by parsing the POM tree instead of grepping (§6.8).  
- ❌ **CodeKB unavailable** — no `mcp__codekb__*` tools exposed; `ToolSearch` returns *"No matching deferred tools found"*. **Sixth consecutive iteration.** Old-code mapping used direct reads (8 main + 4 test sources).  
- ⚠️ **`diff` and `strings` are NOT installed in this sandbox.** Use `md5sum`/`cmp` and `grep -ao` instead.  
  
---  
  
## 4. 💻 Code Changes  
  
**No new code was authored this iteration.** The changes below were restored verbatim from `81a61e3` and re-verified. They are recorded in full **because the reset keeps discarding them**.  
  
### 4.1 🔴 The one historical compilation error — Spring 7 extension point  
  
`src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` — Spring replaced the buffered byte-array hook with a streaming one:  
  
```diff  
- protected String generateETagHeaderValue(byte[] bytes) {  
-     final HashCode hash = Hashing.sha512().hashBytes(bytes);  
-     return "\"" + hash + "\"";  
+ protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException {  
+     final HashCode hash = Hashing.sha512().hashBytes(inputStream.readAllBytes());  
+     return (isWeak ? "W/\"" : "\"") + hash + "\"";  
  }  
```  
  
- 🔬 **Verified against the resolved jar, not from recall:** `javap -p` on `ShallowEtagHeaderFilter` from `spring-web-7.0.11.jar` declares `protected String generateETagHeaderValue(java.io.InputStream, boolean) throws java.io.IOException` — **exactly** the overridden signature.  
- ✅ SHA-512 digest and strong-ETag quoting preserved **byte-for-byte** on the default path. The `isWeak` branch is behaviour the old signature could not express; `W/` matches Spring's own implementation. Consuming the stream is safe — the caller writes the body from its own cached buffer.  
- 🔁 **The reset reverts this file to the `byte[]` signature every iteration.** It is the single guaranteed compilation error if recovery is ever unavailable.  
  
### 4.2 📦 Dependency reconciliation — the 7 decisions no recipe makes  
  
🎯 **Authoritative fallback record. If no commit is reachable in a future iteration, re-derive from here.**  
  
| Coordinate | Recipe output | Reconciled to | Why |  
| --- | --- | --- | --- |  
| `repo.spring.io/milestone` | `http://` | **removed** | Logged unreachable in both phases; Maven 3.9 blocks plain HTTP. Boot 4.0.10 is GA on Central |  
| `org.codehaus.groovy:groovy-all` | 2.4.16 + `dependencyManagement` pin | **`org.apache.groovy:groovy`, test scope, BOM-managed 5.0.8** | Groovy 2.4 cannot read class-file v69; groupId moved at Groovy 4. Pin **deleted**, not re-pinned. No main source is Groovy |  
| `spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** (single `spock.version` property) | Spock 1.x is a JUnit 4 runner, Groovy-2.4-only. Its now-dead `groovy-all` / `junit` exclusions dropped |  
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Spock 1.x's mocking backend only; Spock 2 uses byte-buddy. cglib 3.1's bundled ASM cannot parse JDK 25 bytecode — and it was shipping in the jar. Verified unreferenced across `src/` |  
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | Predates JDK 25. `-jre` classifier retained deliberately — a bare `33.8.0` does not exist on Central |  
| `commons-io` | 2.4 | **2.22.0** | Newest on Central; not BOM-managed. `FileUtils.ONE_MB` usage unchanged |  
| `spring.version` property | `4.1.1.RELEASE` | **removed** | Dead since the Boot parent arrived — a stale trap for the next reader |  
  
- ✅ **No explicit version remains on any BOM-managed coordinate.** Re-read from the pom: the only `<version>` elements are the project's own `0.0.1-SNAPSHOT`, parent `4.0.10`, `maven-compiler-plugin` 3.16.0, `gmavenplus-plugin` 5.1.0, `${spock.version}` ×2, `commons-io` 2.22.0, `guava` 33.8.0-jre. **None of the last four is managed by Boot 4.0.10.**  
- ✅ **Jakarta-only on the resolved 92-dep tree:** `jakarta.servlet-api` 6.1.0 · `jakarta.annotation-api` 3.0.0 · `jakarta.activation-api` 2.1.4 · `jakarta.xml.bind-api` 4.0.5 · `micrometer-jakarta9` 1.16.9 · Tomcat 11. **Zero Java EE `javax.*` artifacts**; no JUnit 4, no cglib, no `org.codehaus.groovy`.  
- 🔬 **Jackson, stated precisely:** `tools.jackson.core:*` is **3.x** while `com.fasterxml.jackson.core:jackson-annotations` is **2.x**. Jackson 3 still consumes annotations from the `com.fasterxml` groupId, so that 2.x coordinate is **correct by design, not stale or mixed**. 🎯 A CVE scan will flag the `com.fasterxml` groupId — it must **not** be "fixed" by forcing a 3.x version that does not exist.  
  
### 4.3 🧪 The dead test suite — revived  
  
- ➕ `gmavenplus-plugin` 5.1.0 (`compileTests`, `targetBytecode=25`) — **nothing otherwise compiled `src/test/groovy`**.  
- ➕ Surefire `<includes>` widened with `**/*Spec.java` — the file is `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`, a **pre-existing filename/classname mismatch**. Surefire matches the *class* name, so the default `*Test` include never found it.  
- 📈 Result: **0 tests → 12 passing**, confirming 12 `def '…'()` spec methods in the source.  
- ⚠️ **The build's most fragile point:** remove that include or the gmavenplus execution and the suite silently stops running **while the build stays green**.  
  
### 4.4 🧊 Cold-resolution proof — built from an empty local repository  
  
```  
rm -rf /tmp/m2-cold-75  
mvn -B -Dmaven.repo.local=/tmp/m2-cold-75 clean install   → BUILD SUCCESS (Tests run: 12)  
```  
  
- 🧊 **Genuinely cold:** the directory did not exist beforehand and ended at **104 MB / 201 jars**.  
- ✅ **Cold ≡ warm resolution:** 92 dependencies each, identical md5 **`6223a195e42060665972fc05985e9a93`**. **No version is cache-dependent; no coordinate is fabricated.**  
- ✅ **0 `[WARNING]` and 0 `[ERROR]` lines in the cold build too**, not just the warm one.  
- ⚠️ **Do not read `grep -c "Downloaded from"` as a download count** — `-B` batch mode suppresses transfer logging. The populated directory, not the log, is the evidence.  
  
### 4.5 📝 `logback.xml` · 🧹 `FileSystemPointer`  
  
- An inline `<appender>` nested inside `<root>` attaches nothing — the service emitted **no logs at all**. Named the console appender and referenced it via `<appender-ref>`. Logback config errors: 1 ERROR + 1 WARN → **0**. ✅ Confirmed working: the test run emits formatted `TRACE`/`DEBUG` lines from `c.n.d.ExistingFile`.  
- `Files.hash(target, Hashing.sha512())` → `Files.asByteSource(target).hash(Hashing.sha512())`. Same digest; clears the deprecation. ✅ **0 deprecation warnings** in the build.  
  
### 4.6 ✅ Test integrity  
  
- **No test deleted, disabled, skipped, excluded or weakened; no assertion relaxed.** `git diff 73556be -- src/test/groovy src/test/resources` is **empty** — the suite is byte-for-byte identical to the **pre-upgrade** original. Zero `@Ignore`/`@Disabled`/`skipTests`/`<excludes>` markers anywhere.  
- The only test-source edit is the `Sha512ShallowEtagHeaderFilter` **fixture** (§4.1) — required by the Spring 7 signature; it asserts nothing.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
| Source | Figure |  
| --- | --- |  
| OpenRewrite phase 1 (`Estimate time saved:`, line 100) | **1h** |  
| OpenRewrite phase 2 (`Estimate time saved:`, line 246) | **2h 32m** |  
| **OpenRewrite self-reported total** | **3h 32m** |  
| Recomputed from the 42 non-zero `SourcesFileResults` rows | **3h 27m** (3600 s + 8820 s = 12 420 s) |  
  
- ✅ **The two figures agree to within 2.4%**, so the headline is corroborated by the per-row data.  
- 🔬 **Every non-zero row is 300 s except `RemoveDuplicateDependencies` at 120 s.** 📌 Correcting an inherited claim: `UpgradeParentVersion`'s "4500 s" is an **aggregate of 15 rows**, not a single largest row. Phase 2's recomputed 8820 s is **300 s (exactly one row) below** its self-reported 2h 32m.  
- 🤖 **Genuinely automated and genuinely time-saving (~1.5–2h):** walking the Boot `1.2.3 → 4.0` parent ladder across 15 applied rungs, the Spring Framework `5.0 → 6.0` ladder, the `starter-web → starter-webmvc` rename, the `java.version`/compiler-`release` switch, `@Autowired` removal, `new Integer(…)` → `valueOf`, the JUnit 4→5 exclusion dance. Hand-deriving that version ladder is exactly the error-prone lookup work recipes do well.  
- 🧑‍💻 **NOT saved by automation (~3–4h of expert work):** all 7 dependency reconciliations (§4.2), the Spring 7 ETag signature change, the Groovy 2.4 → 5.0 / Spock 1 → 2 toolchain revival, the cglib removal, the logback fix. The recipes left a tree that **could not resolve or compile**; each needed judgment and jar inspection.  
- 📉 **Net realistic saving for a manual upgrade of this module: ~2–3 hours**, against a total effort of roughly 5–7 hours. **Automation covered the mechanical ~35–40%, not the majority.**  
- ⚠️ **Iteration-75's own apparent saving (~2–3h) is an artifact of a bug, not of the tooling.** Recovering `81a61e3` avoided re-deriving §4.2. **That must NOT be credited as a tooling benefit — it is the reset defect's cost being partially refunded.** Fixing the reset removes both the cost and the "saving"; counting it overstates the toolkit by roughly 2× on this module.  
  
---  
  
## 6. 📝 Next Steps  
  
All items are **non-blocking**; none prevented this iteration from completing.  
  
### 6.1 🚨 Process risks — escalate first  
  
- 🚨 **The `pom.xml` reset has now recurred SIX iterations running (70–75).** `progress.json` names `73556be` every time; the `DependenciesInUse` table holds the same single row — `org.mockito:mockito-core:1.10.19`, the mockito Boot **1.2.3** pulls (Boot 4.0.10 pulls 5.20.0) — **byte-identical across iterations 73, 74 and 75.** **Confirmed harness-loop defect — fix it at the loop.** Six iterations of compute have been spent re-doing work that is already correct.  
- 🎯 **Keep the recovery playbook as the first action of the next iteration** — it has now worked four times:  
  1. `git reflog | grep "Upgrade to Java 25"` → newest sha (75 used `81a61e3`; 74 used `ebcdba9`; 73 used `4095916`).  
  2. `git diff <sha> -- pom.xml src/` **first** — confirm the commit *supersedes* the recipe output. **The tell that it is safe:** the two recipe-touched sources (`MainApplication.java`, `DownloadController.java`) are **absent from the diff**, and the pom diff shows only reconciliations being *undone*.  
  3. `git checkout <sha> -- pom.xml src/`, then `mvn -B clean install`.  
  - §4.2 is the authoritative fallback if no commit is ever reachable; §4.1 is the one compilation error to expect.  
- 🚨 **The injected carry-over is length-truncated and silently drops hard constraints.** This iteration's copy again ended mid-table in §6.2, omitting §6.3–§6.8 — five *"do not do this"* warnings. 🎯 **Read `/data/iteration-<N-1>/summary.md` from disk; never rely on the injected text.**  
- 🚨 **The "Stay on the `javax.*` namespace" boilerplate recurred this iteration — in a late follow-up turn, AFTER the build was already green — and was again NOT applied. It must never be.**  
  - 🎯 **It can arrive at ANY turn.** Do not conclude from the opening prompts alone that it is absent: the opening prompts here contained only iteration 74's echoed warning plus the **correct** guardrail.  
  - 🧭 It is **vacuous at source level and impossible at dependency level**, re-verified at three levels this iteration:  
  
| Level | Check | Finding |  
| --- | --- | --- |  
| Source | `grep -rE '^import (javax\|jakarta)\.' src/` | **zero of each** — no source names either namespace |  
| Dependency | Java EE `javax.*` artifacts in the resolved 92-dep tree | **zero** — jakarta-only |  
| Bytecode | `ShallowEtagHeaderFilter.class` from the cold-resolved `spring-web-7.0.11.jar` | **zero `javax/servlet`**; six `jakarta/servlet` — `FilterChain`, `ServletException`, `ServletRequest`, `ServletResponse`, `http/HttpServletRequest`, `http/HttpServletResponse` |  
  
  - ⚠️ Honouring it would mean downgrading Spring **7.0.11 → ≤5.3** and Boot **4.0.10 → ≤2.7**, discarding the upgrade this job exists to deliver and breaking the JDK 25 target. ✅ Matches the standing guardrail: migrate to jakarta **only** on a jakarta line (which this is), and **never downgrade a dependency to a javax-based version** to get past a build issue. **Applying it is the one change guaranteed to break a currently-green build.**  
- 🎯 **The durable fix for all of the above is outside this sandbox:** merge the upgraded state to `main`, or stop the loop resetting `pom.xml`.  
  
### 6.2 ⛔ Blocked validation — must move to CI  
  
- 🔐 **CVE scanning on resolved coordinates is impossible in this sandbox — re-probed this iteration, not inherited:**  
  
| Probe | Result |  
| --- | --- |  
| `https://api.osv.dev/v1/query` | `000` (unreachable) |  
| `https://services.nvd.nist.gov/rest/json/cves/2.0` | `000` (unreachable) |  
| `https://repo.maven.apache.org/maven2/` | `200` |  
| `trivy` / `grype` / `osv-scanner` / `dependency-check` / `snyk` | **all ABSENT** |  
  
- 🎯 **Run the scan in CI against the *resolved* coordinates** (`mvn dependency:list`), never the declared ones. This is the **only** material validation gap left.  
- ⚠️ **3 of the 4 injected dependency learnings do not apply** — re-confirmed against this run's cold tree: "bump Boot to 3.5.x for Spring 6.2" is **surpassed** (Boot 4.0.10 / Spring 7.0.11); a `jackson-bom.version` override would have **no effect** and risks forcing a nonexistent 3.x annotations coordinate (§4.2); the logback/assertj/xmlunit2/json-smart overrides are **redundant** (all BOM-managed and undeclared). ✅ The 4th **is** applied — it is why Guava is pinned `33.8.0-jre` and why every pin was confirmed to resolve **cold** rather than assumed.  
- 🔁 **Re-run the toolkit's post-verification step.** Harness-owned; `post_verification: "not_started"`, and the toolkit Spring assertion has never been emitted for this run (§1a).  
  
### 6.3 🔭 Validation recommended before release  
  
- ✅ **Cold-repository rebuild: DONE** (§4.4). CI should own it as a standing gate, but it is **not** an open gap.  
- 🧵 **Add a CI assertion that the build reports `Tests run: 12`.** Guards the fragile Groovy/Surefire wiring (§4.3), which can regress silently while the build stays green.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither route depends on it, but no test can prove what external callers send.  
- 📅 **`@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>`** binds via `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. **Positively confirmed working** — the 3 `If-Modified-Since` specs pass. Still one deprecation-for-removal from breaking; `Optional<Instant>` would remove the exposure. Left alone as a behaviour change outside upgrade scope.  
- 🧵 **`spring.threads.virtual.enabled=true` deliberately NOT enabled** for this blocking, download-heavy workload: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first. ✅ Confirmed absent from `src/` and `pom.xml`.  
  
### 6.4 📦 Fat-jar packaging — ordering constraint  
  
- ℹ️ `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar. This matches the original build and was left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect, not fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with fat-jar packaging, never after.**  
  
### 6.5 📌 Pin to watch — Spock vs. JUnit Platform major  
  
- ⚠️ Spock `2.5-groovy-5.0` is published against `junit-bom:5.14.x` but runs here on Boot-managed **JUnit 6.x** — a platform major it was not compiled against. All 12 specs pass, but neither project certifies the pairing.  
- ✅ `2.5-groovy-5.0` remains correct because the Boot BOM manages Groovy **5.0.8**; the `groovy-6.0` variant would need a Groovy 6 line the BOM does not manage.  
- 🚫 Do **not** react by pinning `junit-jupiter.version` back to 5.x — that drags `spring-test` 7.0.11 off its own tested platform. Prefer a newer Spock when one ships with Platform 6 support. ✅ Confirmed no junit version/BOM pin exists.  
  
### 6.6 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — architecture, not migration. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.web.filter` package purely to reach a `protected` method. Promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Pruning the redundant `org.springframework:*` declarations — 7 of the 9 are removable**, since `spring-boot-starter-webmvc` transitively supplies `spring-core`, `spring-context`, `spring-web`, `spring-beans`, `spring-webmvc`, `spring-aop`, `spring-expression`. ⚠️ **`spring-context-support` is NOT in that set and must stay**; **`spring-test` must also stay** (it is excluded from `spring-boot-starter-test`). Purely cosmetic — **an iteration that prunes all 9 will break the build.**  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`**, so the `**/*Spec.java` Surefire include reads as obvious rather than arbitrary (§4.3).  
- 🧹 **`commons-codec` is declared but unused** — all hashing goes through Guava. Removal candidate, but BOM-managed so not stale.  
- 🧹 **Delete the unused `Integer temp`** local in `MainApplication.main` — dead in the original, correctly de-deprecated by the recipe, still pointless.  
- 🤖 **Re-index CodeKB for this module** — unavailable for the sixth consecutive iteration.  
  
### 6.7 ⬆️ Spring Boot line  
  
- 📍 On **4.0.10**. **Re-probed against Central this iteration:** `spring-boot-starter-parent:4.0.10` → **200**, `4.0.11` → **404**, `4.0.12` → **404**. This is the latest patch of the selected track, mapping to Spring Framework 7.0, and it resolves from a cold repository (§4.4).  
- 📈 Moving up a line was **deliberately not done**: the 4.0 line builds, is internally consistent, and standing guidance is to avoid gratuitous bumps. Revisit if 4.0 leaves support or if §6.2's CVE scan forces it.  
- ℹ️ `maven-compiler-plugin`'s newest Central `<release>` is a `4.0.0-beta`. **Deliberately not adopted** — 3.16.0 is the newest stable; a beta plugin has no place in a production build.  
  
### 6.8 ⚠️ Measurement traps for future iterations  
  
Each time a quick one-liner appeared to refute an inherited claim, **the inherited claim was right and the one-liner was wrong.** Parse structure, not line proximity.  
  
- 🚨 **`estimatedTimeSaving` is column 5 of `SourcesFileResults.csv`, not the last column.** The last is `cycle` (almost always `1`), so `awk -F, '$NF>0'` returns **279/505** instead of the correct **12/30**. Parse by header name.  
- 🚨 **Do not count `org.springframework:*` declarations with `grep -A1 '<groupId>org.springframework</groupId>'`.** It returns **10** artifactIds and appears to show a duplicate `spring-test`. The tenth hit is the `<exclusion>` nested inside `spring-boot-starter-test`, which legitimately repeats that pair. **XML-parsed count is 9, no duplicate.**  
- 🚨 **`grep 'Estimate time saved\|javax\|effective Spring' code-upgrade.log` hits the Claude transcript too.** The file carries the CLI session from line 258 onward, including the echoed carry-over and this report's own `Write` call. **Restrict toolkit claims to lines 1–257.**  
- 🚨 **`grep -nE 'http://' pom.xml` returns 2 hits that are NOT repositories** — they are the POM XML-schema namespace declarations on lines 1–2. The `repo.spring.io` milestone repository is genuinely gone.  
  
---  
  
## ✅ Verification Results  
  
| Check | Result |  
| --- | --- |  
| `mvn -B clean install` (Corretto 25.0.5.1) | ✅ **BUILD SUCCESS** (4 runs this iteration) |  
| Build from **empty local Maven repository** | ✅ **BUILD SUCCESS** — 201 jars / 104 MB resolved fresh |  
| Cold vs. warm dependency resolution | ✅ **identical** — 92 deps, md5 `6223a195e42060665972fc05985e9a93` |  
| Compilation errors | ✅ **0** (none encountered; recovered state compiled clean first attempt) |  
| Maven `[WARNING]` / `[ERROR]` lines | ✅ **0** / **0** (warm *and* cold) |  
| Deprecation warnings | ✅ **0** |  
| Malformed-model warning (duplicate `spring-test`) | ✅ **0** (was 1 per recipe scan, log lines 5 and 115) |  
| Main / test sources compiled | ✅ 8 Java · 3 Java + 1 Groovy (Groovy 5.0.8, bytecode 25) |  
| Tests | ✅ **12 run, 0 failures, 0 errors, 0 skipped** — warm and cold (was 0 executed at baseline) |  
| Tests deleted / disabled / weakened | ✅ **none** — test sources **byte-for-byte identical to the pre-upgrade commit** `73556be` |  
| Effective Spring Framework | ✅ **7.0.11** across all 9 artifacts — target reached and exceeded (`dependency:list` cold + warm, plus applied-recipe evidence; **toolkit assertion never emitted**, §1a) |  
| Effective Spring Boot | ✅ **4.0.10** — latest patch of the 4.0 line (`4.0.11`/`4.0.12` → 404) |  
| `javax.*` / `jakarta.*` imports in `src/` | ✅ **zero of either** — no source names either namespace |  
| Java EE `javax.*` artifacts in resolved tree | ✅ **none** — jakarta-only, confirmed at bytecode level too |  
| Mixed javax/jakarta artifacts | ✅ **none** (Jackson annotations 2.x is by-design, §4.2) |  
| JUnit 4 / cglib / `org.codehaus.groovy` in tree | ✅ **none** — JUnit 6.x, byte-buddy, `org.apache.groovy:groovy` 5.0.8 |  
| Explicit versions on BOM-managed coordinates | ✅ **none** (only guava, commons-io, spock pinned — none BOM-managed) |  
| Stale pom markers (`spring.version`, `repo.spring.io`, `*.RELEASE`, cglib, codehaus) | ✅ **none** |  
| Fabricated / unresolvable coordinates | ✅ **none** — proven by the cold-repo build, not assumed |  
| Logback configuration errors | ✅ **0** (formatted log output confirmed in the test run) |  
| Artifact produced | ✅ `target/download-server-0.0.1-SNAPSHOT.jar` |  
  
ℹ️ **Changes are left uncommitted in the working tree** for the harness's commit / PR step, matching the pattern that produced PRs for iterations 70–74.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 15 minute(s)
- ⏳ Estimated time saved: 17 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 5.235360  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
