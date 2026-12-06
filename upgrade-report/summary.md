# 📊 Executive Report — Java 25 Version Upgrade (Iteration 81)  
  
**Module:** `com.nurkiewicz.download:download-server` · **Starting commit:** `73556be`  
**Baseline the recipes actually saw:** Spring Boot **1.2.3.RELEASE** · `source/target` **1.8** · `compiler:3.0` · `surefire:2.17`  
**Delivered:** JDK **25** · Spring Boot **4.0.10** · Spring Framework **7.0.11** · Jakarta EE 11  
**Outcome:** `mvn -B clean install` → ✅ **BUILD SUCCESS** · **0 compilation errors** · **0 `[WARNING]`/`[ERROR]`** · **12/12 tests passing** (warm *and* cold)  
  
> 📐 **Evidence policy.** Every claim is taken from what `code-upgrade.log` shows was **actually applied** — the `Changes have been made to … by:` blocks and the OpenRewrite `SourcesFileResults` data tables — **never** from `Starting …` intent lines. The **toolkit-only region is lines 1–257**; the CLI handoff sits at `:255–257` and `[system] init` at `:258`. The file was **1522** lines when this report was written and grows live, so **any citation past line 258 is CLI transcript, not toolkit output**, and is not used as evidence.  
  
---  
  
## 1. 🎯 Executive Summary  
  
This iteration delivers the `download-server` module on **JDK 25 with Spring Boot 4.0.10 and Spring Framework 7.0.11**, finishing with a fully green `mvn -B clean install` — zero compilation errors, zero Maven warnings, and 12 of 12 tests passing, verified both warm and from a genuinely empty local Maven repository. Both OpenRewrite phases reported `BUILD SUCCESS` (`log:102`, `:248`) and between them changed exactly **three files**, but the state they produced could neither resolve nor compile: a Boot 4.0.10 parent still paired with Groovy 2.4, Spock 1.0, cglib 3.1, Guava 29, Commons IO 2.4 and a plain-`http://` milestone repository. Closing that gap is the Claude build-fix leg's job. **For the twelfth consecutive iteration the harness reset `pom.xml` to the pre-upgrade original before the recipes ran**, so all prior reconciliation work had been discarded again; it was recovered from iteration 80's commit `62b761e` after being proven a lossless superset, then independently re-verified.  
  
- ✅ **The upgrade is complete and verified.** Compiles and tests green on JDK 25 (Amazon Corretto 25.0.5.1, aarch64). **Four `clean install` runs this iteration — three warm plus one from a genuinely empty local Maven repository**, all `BUILD SUCCESS`, so no coordinate is inherited from a warm cache.  
- 🧑‍💻 **Zero compilation errors were encountered.** The recovered state compiled clean on the **first attempt**, so **no new code was authored**. The work was recovery, independent verification, and a per-item compliance audit.  
- 🚨 **The `pom.xml` reset recurred for the TWELFTH consecutive iteration (70–81).** `progress.json` names `"commit": "73556bed…"` — the pre-upgrade original — so both recipes re-ran against Boot 1.2.3. **Harness-loop defect; fix it at the loop, not in the module.**  
- 🔬 **Proven by byte-identity across SEVEN iterations.** `DependenciesInUse.csv` is `md5 09d5dcfe5e2811ae97aca656648cd08f` — byte-identical to iterations 75–80 (as is `ExplainDependenciesInUse.csv`, `8d866b50…`) — still holding the single row `org.mockito:mockito-core:1.10.19`, the mockito Boot **1.2.3** pulls, against the **5.20.0** the delivered tree actually resolves.  
- 🧪 **The highest-value outcome is verification, not the error count.** A suite that had **never executed** under the baseline `surefire:2.17` now runs **12 passing specs**. This iteration's own `initial-build.log` contains **zero `Tests run` lines**.  
- ⚠️ `initial_build: "success"` in `progress.json` is **misleading** — that build ran the pre-reset, Boot-1.2.3 / Java-1.8 tree and executed **no tests**.  
  
### 1a. ⚠️ The Spring outcome, stated precisely  
  
- 🚨 **The toolkit's own Spring assertion was NEVER emitted for this run — in either direction.** Counted **inside the toolkit region (lines 1–257)**:  
  
| Pattern | Hits in toolkit region (1–257) | Hits file-wide |  
| --- | --- | --- |  
| `Verified: effective Spring Framework version …` | **0** | 2 (`:484`, `:485`) |  
| `WARNING: … still < 5.3` | **0** | 2 (`:484`, `:485`) |  
  
  ⚠️ **Both file-wide hits sit past line 258, inside the CLI transcript** — they are the *previous* report's own evidence table being echoed into the log. They are **not evidence** and must not be cited as such.  
- ✅ **This is NOT an incomplete Spring upgrade.** The ≥5.3 target is reached and far exceeded — **Spring Framework 7.0.11**. Because the toolkit assertion is absent, the outcome is reported from *applied* recipe results and the data tables:  
  
| Evidence source | What it shows |  
| --- | --- |  
| `log:187–224`, inside the `Changes have been made to pom.xml by:` block opened at `:169` | the **applied** ladder `UpgradeSpringFramework_5_0` (:187) → `5_1` (:189) → `5_2` (:192) → `5_3` (:196) → `6_0` (:210), then `JakartaEE10` (:211) → `JavaxMigrationToJakarta` (:212) → `JavaxServletToJakartaServlet` (:213) → `AddDependency` (:214) |  
| `log:223–224` — applied and **parameterised**, read verbatim | `UpgradeParentVersion: {groupId=org.springframework.boot, artifactId=spring-boot-starter-parent, newVersion=4.0.x}` · `ChangeDependency: {oldArtifactId=spring-boot-starter-web, newArtifactId=spring-boot-starter-webmvc, newVersion=4.0.x}` |  
| `SourcesFileResults.csv` (phase 2), parsed by header name | **15** applied `UpgradeParentVersion` rows + **7** `UpgradeDependencyVersion`, each a non-zero saving |  
| `mvn dependency:list` — cold and warm, this iteration | **all 9** `org.springframework:*` artifacts at **7.0.11** (aop, beans, context, context-support, core, expression, test, web, webmvc); parent **4.0.10**; `java.version` property **25** |  
  
- 📌 Treat **7.0.11 as `dependency:list` + applied-recipe evidence gathered here, not a toolkit assertion.** `progress.json` reads `post_verification: "not_started"`.  
- ℹ️ **The one toolkit NOTE emitted (line 254), verbatim:** *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected. Any non-Boot modules are not upgraded by the Spring Boot recipe and must be validated/upgraded separately (Claude build-fix leg)."* Those are the **9** bare `org.springframework:*` declarations (XML-parsed) — now **all BOM-managed at 7.0.11 with no explicit versions**, so the gap the NOTE warns about is closed.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Phase A — 🤖 OpenRewrite, what was *actually applied*  
  
| Phase | Active recipe | Files actually changed | Non-zero rows | Self-reported | Wall clock |  
| --- | --- | --- | --- | --- | --- |  
| 1 | `com.amazonaws.java.migrate.UpgradeToJava25` (log:42) | `pom.xml`, `MainApplication.java` | **12 of 279** (3600 s) | **1h** (log:100) | 33.1 s (log:104) |  
| 2 | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` (log:154) | `pom.xml`, `DownloadController.java` | **30 of 505** (8820 s) | **2h 32m** (log:246) | 1 m 06 s (log:250) |  
  
- 📊 **Phase 1 applied leaves (Java 25)** — tallied from the 12 non-zero rows, cross-read against the `Changes have been made …` blocks at log:55–98: `UpdateMavenProjectPropertyJavaVersion` **×5** (`java.version` → 25, once per rung of the 8→11→17→21→25 ladder) · `UpgradePluginVersion` ×2 · `UpgradeDependencyVersion` ×2 · `UseMavenCompilerPluginReleaseConfiguration` ×1 · `AddMockitoJavaAgentToMavenSurefirePlugin` ×1 (the surefire `-javaagent` byte-buddy line) · `PrimitiveWrapperClassConstructorToValueOf` ×1 (log:90 — **the only source change**, on `MainApplication.java`). **Every row is 300 s.**  
- 📊 **Phase 2 applied leaves (Boot 4.0)** — from the 30 non-zero rows, matching the blocks at log:169–244: `UpgradeParentVersion` **×15** (the `1.2.3 → 4.0.x` parent ladder) · `UpgradeDependencyVersion` ×7 · `ExcludeDependency` ×2 + `RemoveExclusion` ×2 (the JUnit 4→5 dance) · `AddDependency` ×1 (`jakarta.servlet-api`, log:214) · `ChangeDependency` ×1 (`starter-web` → `starter-webmvc`, log:224) · `RemoveDuplicateDependencies` ×1 (log:216) · `NoAutowiredOnConstructor` ×1 (log:242 — **the only source change**, on `DownloadController.java`).  
- ✅ **Recipe tally from the data tables matches the log's applied lists exactly** — 12 and 30 rows, summing to 3600 s and 8820 s. **Every non-zero row is 300 s except `RemoveDuplicateDependencies` at 120 s** (the only two distinct saving values across both phases).  
- ⚠️ **Row counts are mostly bookkeeping.** Only **42 of 784** `SourcesFileResults` rows carry a non-zero saving; the rest cover files that were *parsed*, not modified. `git diff` confirms only the 3 files above were changed by the recipes.  
- ✅ **Phase 1's Java-25 switch demonstrably took effect:** phase 2's pre-rewrite compile runs `compiler:3.16.0` with `javac [debug release 25]` (log:136–138), where phase 1's ran `compiler:3.0` with no release flag (log:24).  
- 🔬 **The deprecation warning moved between phases, proving the recipe's source fix landed:** phase 1's pre-rewrite compile flags `MainApplication.java` (log:27 — the `new Integer(…)` the recipe then fixed); phase 2's flags `FileSystemPointer.java` instead (log:139 — the Guava `Files.hash` the **build-fix leg** then fixed, §4.5). The final build has **0 deprecation warnings**.  
- 🧹 `RemoveDuplicateDependencies` fixed a **genuine pre-existing pom defect** — the duplicate `spring-test:4.1.6.RELEASE`, warned at log:5 (phase 1, "line 144") and again at log:115 (phase 2, "line 164"). ✅ The final pom emits **no malformed-model warning**.  
- 🧭 **The namespace migration was performed by the recipe, toward jakarta** (`JavaxServletToJakartaServlet`, log:213). Spring 7 / Tomcat 11 are **jakarta-only** — there is no javax variant to stay on (§6.1).  
- 🌐 **Repository failures logged in the toolkit region:** `http://repo.spring.io/milestone/` (plain HTTP, blocked by Maven 3.9's `maven-default-http-blocker`) at **log:53 and :165**, plus `repository.apache.org` (:54, :167), `oss.sonatype.org` (:166) and `central.sonatype.com` (:168) snapshot repos. The milestone repo is removed in the build-fix leg; Boot 4.0.10 is GA on Central.  
- ⚠️ **Both phases log `sun.misc.Unsafe::objectFieldOffset` terminal-deprecation warnings from Caffeine 2.9.3** (log:46–49, :158–161) — that is **OpenRewrite's own dependency**, not the application's. It does not appear in the module's resolved tree and needs no action.  
- 🖥️ **Build environment (log:1, :111):** 16 CPUs, ForkJoinPool common parallelism 15, no toolkit JVM memory cap, no toolkit test-fork flags.  
  
### Phase B — 🧑‍💻 Claude CLI build-fix leg  
  
| Step | Detail |  
| --- | --- |  
| 1. Read iteration 80's summary **from disk** | All **363** lines of `/data/iteration-80/summary.md`. The injected carry-over was **length-truncated**, ending mid-table with an explicit `[truncated]` marker and dropping §6.2–§6.8 entirely |  
| 2. Locate the recovery point | `git reflog \| grep "Upgrade to Java 25"` → **`62b761e`** (iteration 80) |  
| 3. **Prove the recovery lossless BEFORE applying** | `git diff --stat 62b761e -- pom.xml src/`: exactly **4 files** (`pom.xml`, `FileSystemPointer.java`, `logback.xml`, `Sha512ShallowEtagHeaderFilter.java`), with the two recipe-touched sources (`MainApplication.java`, `DownloadController.java`) **absent from the diff** — byte-identical. Every pom hunk showed only reconciliations being *undone* |  
| 4. Apply | `git checkout 62b761e -- pom.xml src/` → residual `git diff 62b761e` **empty, scoped AND unscoped** |  
| 5. Re-verify independently | 4 builds incl. cold-repo resolution from an empty directory, 92-dep audit, XML-parsed pom audit, **1774-entry scoped flattened-BOM audit**, **3-level namespace probe all re-run first-hand**, must-not-exist guard sweep, per-file md5 test-integrity digests against pre-upgrade `73556be`, Central metadata re-probes, first-hand scanner/advisory probes |  
| 6. Compliance re-audit against the customer instructions | Every item re-checked. Two checks first drafted as *inherited* (the bytecode namespace level and the §6.2 scanner/advisory probes) were **then actually executed**; both returned exactly as stated. ✅ Every claim in this report is now first-hand |  
  
---  
  
## 3. 🧰 Tools Used  
  
- ☕ **Java SDK — Amazon Corretto 25.0.5.1** (`OpenJDK 25.0.5.1+2-LTS`, aarch64), read from `java -version` this iteration. All compilation at `javac [debug parameters release 25]`; Groovy test bytecode also targeted to 25.  
- 🤖 **OpenRewrite `rewrite-maven-plugin` 6.42.0** (log:17, :41, :153) — two AWS-curated recipe trees, both reporting `BUILD SUCCESS`:  
  - `com.amazonaws.java.migrate.UpgradeToJava25` → `OfficialUpgradeToJava25WithoutIfElseIfToSwitch` → `…Java21…` → `UpgradeToJava17` → `Java8toJava11`, plus `UpgradeBuildToJava21/25` and `UpgradePluginsForJava21/25`  
  - `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` → the full `2_0 → 3_5 → 4_0` ladder, `UpgradeSpringFramework_5_0…6_0`, `JakartaEE10`, `SpringBoot2JUnit4to5Migration`, `UpgradeApacheHttpClient_5`  
  - 📊 Data tables emitted to `target/rewrite/datatables/…` (log:52, :164): `SourcesFileResults`, `RecipeRunStats`, `DependenciesInUse`, `ExplainDependenciesInUse`  
- 🧠 **Claude CLI (Claude Code) version 2.1.335 — model `global.anthropic.claude-opus-5` (Claude Opus 5)**, per `code-upgrade.log:256–258`. Ran the automated build-fix leg, the verification sweep and this report.  
- 🔨 **Apache Maven 3.9.16** · `maven-compiler-plugin` **3.16.0** · `surefire` **3.5.6** · `gmavenplus-plugin` **5.1.0** · `maven-dependency-plugin` (`properties` goal, for the byte-buddy agent path) · `jar` **3.4.2** · `install` **3.1.4**.  
- 🔍 **`git reflog` / `git diff` / `git checkout`** — the decisive tools; recovered `62b761e` and proved the recovery lossless **before** applying it.  
- 🧊 **`mvn -Dmaven.repo.local=/tmp/coldrepo81` + `md5sum`** — cold-repository build and cold-vs-warm resolution comparison.  
- 🧬 **`mvn help:effective-pom`** — flattened every imported BOM (**1774** managed entries, correctly scoped to `<dependencyManagement>`) to prove which versions are BOM-managed and which pins are genuinely required (§4.2).  
- 🔬 **`unzip` + `grep -ao` on the cold-resolved `spring-web-7.0.11.jar`** — read the real servlet namespace from bytecode rather than from recall (§6.1).  
- 🌐 **`curl` + `maven-metadata.xml` / POM fetches** — re-probed Central for the Boot 4.0 patch level and the current `<release>` of each pinned artifact (§6.7).  
- 🐍 **`python3 -I` + `csv` / `xml.etree`** — parsed `SourcesFileResults` **by header name** (filtering `#` metadata lines) to recompute savings and tally recipes, and audited the POM and effective POM by walking the XML tree instead of grepping (§6.8).  
- 🔐 **`md5sum` per test file** — the `diff`/`cmp`/`strings` substitute (all three **confirmed ABSENT** by `command -v` this iteration); used to prove each test file byte-identical to the pre-upgrade original.  
- ❌ **CodeKB unavailable — TWELFTH consecutive iteration.** No `mcp__codekb__*` tools were exposed, so the mandated `search_components` call could not be made. Old-code mapping used direct reads and `git diff` against `73556be`.  
  
---  
  
## 4. 💻 Code Changes  
  
**No new code was authored this iteration.** The changes below were restored verbatim from `62b761e` and re-verified. They are recorded in full **because the reset keeps discarding them**.  
  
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
  
- ✅ SHA-512 digest and strong-ETag quoting preserved **byte-for-byte** on the default path. The `isWeak` branch is behaviour the old signature could not express; `W/` matches Spring's own implementation. Consuming the stream is safe — the caller writes the body from its own cached buffer.  
- 🔬 The clean compile is itself proof the signature matches: a mismatched `@Override` is a compile error.  
- 🔁 **The reset reverts this file to the `byte[]` signature every iteration.** It is the single guaranteed compilation error if recovery is ever unavailable.  
  
### 4.2 📦 Dependency reconciliation — the 7 decisions no recipe makes  
  
🎯 **Authoritative fallback record. If no commit is reachable in a future iteration, re-derive from here.**  
  
| Coordinate | Recipe output | Reconciled to | Why |  
| --- | --- | --- | --- |  
| `repo.spring.io/milestone` | `http://` | **removed** | Logged unreachable in both phases (log:53, :165); Maven 3.9 blocks plain HTTP. Boot 4.0.10 is GA on Central |  
| `org.codehaus.groovy:groovy-all` | 2.4.16 + `dependencyManagement` pin | **`org.apache.groovy:groovy`, test scope, BOM-managed 5.0.8** | Groovy 2.4 cannot read class-file v69; groupId moved at Groovy 4. Pin **deleted**, not re-pinned |  
| `spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** (single `spock.version` property) | Spock 1.x is a JUnit 4 runner, Groovy-2.4-only. Its now-dead `groovy-all` / `junit` exclusions dropped |  
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Spock 1.x's mocking backend only; Spock 2 uses byte-buddy. cglib 3.1's bundled ASM cannot parse JDK 25 bytecode — and it was shipping in the jar |  
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | Predates JDK 25. `-jre` classifier retained deliberately — a bare `33.8.0` **404s**, it does not exist |  
| `commons-io` | 2.4 | **2.22.0** | Current Central `<release>`, re-probed this iteration; not BOM-managed. `FileUtils.ONE_MB` usage unchanged |  
| `spring.version` property | `4.1.1.RELEASE` | **removed** | Dead since the Boot parent arrived — a stale trap for the next reader |  
  
- 🔬 **Proven against the FLATTENED BOM this iteration, not asserted.** `mvn help:effective-pom` + a Python walk **scoped to `<dependencyManagement>`** yields **1774** managed entries. Against that set: `commons-io`, `guava`, `spock-core`, `spock-spring` are **NOT MANAGED** → the 4 explicit pins are **REQUIRED, not overrides** ✅. All **15** version-less declarations resolve from a BOM — 9 `spring-*` → **7.0.11**, 3 boot starters → **4.0.10**, `org.apache.groovy:groovy` → **5.0.8**, `commons-codec` → **1.19.0**, `jakarta.servlet-api` → **6.1.0**. **No coordinate is left without a version source.**  
- ✅ **No explicit version remains on any BOM-managed coordinate.** XML-parsed: of **19** declared dependencies, exactly **4** carry a `<version>` (`${spock.version}` ×2, `commons-io` 2.22.0, `guava` 33.8.0-jre). `<dependencyManagement>` **absent entirely**; `<repositories>` **absent entirely**. Plugins pin only `maven-compiler-plugin` 3.16.0 and `gmavenplus-plugin` 5.1.0.  
- ✅ **Jakarta-only on the resolved 92-dep tree:** `jakarta.annotation-api` 3.0.0 · `jakarta.servlet-api` 6.1.0 · `jakarta.xml.bind-api` 4.0.5 · `jakarta.activation-api` 2.1.4 · `micrometer-jakarta9` 1.16.9. **Zero Java EE `javax.*` artifacts**; no JUnit 4, no cglib, no `org.codehaus.groovy`, no `xml-apis` split-package jar. Test toolchain: `org.apache.groovy:groovy` **5.0.8**, Spock **2.5-groovy-5.0**, JUnit Jupiter/Platform **6.0.3**, Mockito **5.20.0**, byte-buddy **1.17.8**.  
- 🔬 **Jackson, stated precisely:** `tools.jackson.core:jackson-core` and `:jackson-databind` are **3.1.8**, while **exactly one** `com.fasterxml` artifact is present — `jackson-annotations:2.21`. Jackson 3 still consumes annotations from the `com.fasterxml` groupId, so that 2.x coordinate is **correct by design, not stale or mixed**. 🎯 A CVE scan will flag the `com.fasterxml` groupId — it must **not** be "fixed" by forcing a 3.x version that does not exist.  
  
### 4.3 🧪 The dead test suite — revived  
  
- ➕ `gmavenplus-plugin` 5.1.0 (`compileTests`, `targetBytecode=25`) — **nothing otherwise compiled `src/test/groovy`**. Confirmed active: the build logs `Compiled 1 file.`  
- ➕ Surefire `<includes>` widened with `**/*Spec.java` — the file is `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`, a **pre-existing filename/classname mismatch**. Surefire matches the *class* name, so the default `*Test` include never found it.  
- 📈 Result: **0 tests → 12 passing**, warm and cold (`Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 … in com.nurkiewicz.download.DownloadControllerSpec`).  
- ⚠️ **The build's most fragile point:** remove that include or the gmavenplus execution and the suite silently stops running **while the build stays green**. ✅ Both re-verified present.  
  
### 4.4 🧊 Cold-resolution proof — built from an empty local repository  
  
- 🧊 **Genuinely cold:** `/tmp/coldrepo81` was created empty immediately beforehand (`jars before: 0`) and ended holding **201 jars** — the populated directory, not the log, is the evidence. `BUILD SUCCESS`, `Tests run: 12`.  
- ✅ **Cold ≡ warm resolution:** 92 dependencies, md5 **`6223a195e42060665972fc05985e9a93`** — *the same digest iterations 75–80 recorded*, so the recovered state reproduces byte-for-byte across **seven** iterations. **No version is cache-dependent; no coordinate is fabricated.**  
- ✅ **0 `[WARNING]` and 0 `[ERROR]` lines in the cold build too.**  
  
### 4.5 📝 `logback.xml` · 🧹 `FileSystemPointer`  
  
- An inline `<appender>` nested inside `<root>` attaches nothing — the service emitted **no logs at all**. Named the console appender and referenced it via `<appender-ref>`. Logback config errors: 1 ERROR + 1 WARN → **0**. ✅ Confirmed working: the test run emits formatted `TRACE`/`DEBUG` lines from `c.n.d.ExistingFile` and `c.n.d.FileStorageStub`.  
- `Files.hash(target, Hashing.sha512())` → `Files.asByteSource(target).hash(Hashing.sha512())`. Same digest; clears the Guava deprecation flagged at log:139. ✅ **0 deprecation warnings** in the final build — against **2** in the baseline.  
  
### 4.6 ✅ Test integrity  
  
**No test deleted, disabled, skipped, excluded or weakened; no assertion relaxed.** Verified **per file by md5 digest** against the pre-upgrade commit `73556be`:  
  
| Test file | vs. `73556be` |  
| --- | --- |  
| `src/test/groovy/…/DownloadControllerTest.groovy` | ✅ **byte-identical** |  
| `src/test/java/…/FileExamples.java` | ✅ **byte-identical** |  
| `src/test/java/…/FileStorageStub.java` | ✅ **byte-identical** |  
| `src/test/resources/download.txt` | ✅ **byte-identical** |  
| `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` | ⚙️ changed — the §4.1 signature fixture only |  
  
- ✅ **File inventory unchanged: 5 before, 5 after.** A sweep for `@Disabled` / `@Ignore` / `@IgnoreRest` / `Assumption` / `assumeTrue` / `skipTests` / `maven.test.skip` / `testFailureIgnore` / `<excludes>` / `Assert.Skip` across `src/` **and** `pom.xml` returns **0 hits each**.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
| Source | Figure |  
| --- | --- |  
| OpenRewrite phase 1 (`Estimate time saved:`, log:100) | **1h** |  
| OpenRewrite phase 2 (`Estimate time saved:`, log:246) | **2h 32m** |  
| **OpenRewrite self-reported total** | **3h 32m** |  
| Recomputed from the 42 non-zero `SourcesFileResults` rows | **3h 27m** (3600 s + 8820 s = 12 420 s) |  
  
- ✅ **The two figures agree to within 2.4%**, so the headline is corroborated by the per-row data. Both recomputed figures are **identical to iterations 75–80** — further confirmation the recipes re-ran against the same reset baseline.  
- ⏱️ **Actual recipe wall-clock was 1 m 39 s** (33.1 s + 1 m 06 s), against 3h 32m claimed — the estimate prices *human* effort avoided, not machine time.  
- 🤖 **Genuinely automated and genuinely time-saving (~1.5–2h):** walking the Boot `1.2.3 → 4.0` parent ladder across 15 applied `UpgradeParentVersion` rungs, the Spring Framework `5.0 → 6.0` ladder, the `starter-web → starter-webmvc` rename, the `java.version`/compiler-`release` switch, `@Autowired` removal, `new Integer(…)` → `valueOf`, the JUnit 4→5 exclusion dance. Hand-deriving that version ladder is exactly the error-prone lookup work recipes do well.  
- 🧑‍💻 **NOT saved by automation (~3–4h of expert work):** all 7 dependency reconciliations (§4.2), the Spring 7 ETag signature change, the Groovy 2.4 → 5.0 / Spock 1 → 2 toolchain revival, the cglib removal, the logback fix. The recipes left a tree that **could not resolve or compile**; each needed judgment and jar inspection.  
- 📉 **Net realistic saving for a manual upgrade of this module: ~2–3 hours**, against a total effort of roughly 5–7 hours. **Automation covered the mechanical ~35–40%, not the majority.**  
- ⚠️ **Iteration-81's own apparent saving is an artifact of a bug, not of the tooling.** Recovering `62b761e` avoided re-deriving §4.2. **That must NOT be credited as a tooling benefit — it is the reset defect's cost being partially refunded.** Fixing the reset removes both the cost and the "saving"; counting it overstates the toolkit by roughly 2× on this module.  
  
---  
  
## 6. 📝 Next Steps  
  
All items are **non-blocking**; none prevented this iteration from completing.  
  
### 6.1 🚨 Process risks — escalate first  
  
- 🚨 **The `pom.xml` reset has now recurred TWELVE iterations running (70–81).** `progress.json` names `73556be` every time; `DependenciesInUse.csv` is byte-identical across iterations 75–81. **Confirmed harness-loop defect — fix it at the loop.** Twelve iterations of compute have gone into re-doing work that is already correct.  
- 🎯 **Keep the recovery playbook as the first action of the next iteration** — it has now worked **ten** times:  
  1. `git reflog | grep "Upgrade to Java 25"` → newest sha (81 used `62b761e`; 80 used `4274a33`; 79 used `b942ff2`; 78 used `b73950f`; 77 used `e36b6dd`; 76 used `0e3c525`; 75 used `81a61e3`).  
  2. `git diff --stat <sha> -- pom.xml src/` **first**. **The tell that it is safe:** exactly **4 files** appear (`pom.xml`, `FileSystemPointer.java`, `logback.xml`, `Sha512ShallowEtagHeaderFilter.java`), the two recipe-touched sources are **absent from the diff**, and the pom diff shows only reconciliations being *undone*.  
  3. `git checkout <sha> -- pom.xml src/`, re-check `git diff <sha>` is empty **both scoped and unscoped**, then `mvn -B clean install`.  
  - §4.2 is the authoritative fallback if no commit is ever reachable; §4.1 is the one compilation error to expect.  
- 🚨 **The injected carry-over is length-truncated and silently drops hard constraints.** This iteration's copy again ended mid-table with an explicit `[truncated]` marker, dropping **§6.2 through §6.8 entirely** — including every *"do not do this"* warning. 🎯 **Read `/data/iteration-<N-1>/summary.md` from disk; never rely on the injected text.** It worked again: all 363 lines of iteration 80's report were read before any command touched the tree.  
- 🚨 **The "Stay on the `javax.*` namespace" instruction arrived TWICE this iteration, both times AFTER the build was already green, and was correctly NOT applied as a downgrade.** It has now arrived in iterations 75, 76, 78, 79, 80 and 81.  
  - 🧭 It is **vacuous at source level and impossible at dependency level**, re-verified at **three levels, all first-hand this iteration**:  
  
| Level | Check | Finding |  
| --- | --- | --- |  
| Source | imports, FQNs and XML descriptors under `src/` | **0 hits of each namespace** — the full import list is `java.*`, `com.google.common`, `org.springframework.*`, `org.slf4j.*`, `org.apache.commons.*`, `spock.lang.*`. No `xmlns` in `src/` at all. Nothing to convert |  
| Dependency | Java EE `javax.*` artifacts in the resolved 92-dep tree | **zero** — jakarta-only (`jakarta.servlet-api` 6.1.0, `jakarta.annotation-api` 3.0.0, `jakarta.xml.bind-api` 4.0.5, `jakarta.activation-api` 2.1.4) |  
| Bytecode | `unzip` + `grep -ao` on `ShallowEtagHeaderFilter.class` from the cold-resolved `spring-web-7.0.11.jar` | **0 `javax/servlet`**; **6 `jakarta/servlet`** (`FilterChain`, `ServletException`, `ServletRequest`, `ServletResponse`, `http/HttpServletRequest`, `http/HttpServletResponse`) |  
  
  - ⚠️ Honouring it as a downgrade would mean taking Spring **7.0.11 → ≤5.3** and Boot **4.0.10 → ≤2.7**, discarding the upgrade this job exists to deliver and breaking the JDK 25 target. ✅ Matches the standing guardrail, which is **conditional**: migrate to jakarta **only** on a jakarta line (which this is), and **never downgrade a dependency to a javax-based version** to get past a build error. With **zero** compilation errors, there is no error such a downgrade could even be justified by. **Applying it is the one change guaranteed to break a currently-green build.**  
  - 🎯 If a javax deliverable is genuinely wanted, that is a **different target** (Spring Framework 5.3 / Boot 2.7), which caps the JDK below 25 — an explicit scope decision, not a build-fix turn.  
- 🎯 **The durable fix for all of the above is outside this sandbox:** merge the upgraded state to `main`, or stop the loop resetting `pom.xml`.  
  
### 6.2 ⛔ Blocked validation — must move to CI  
  
- 🔐 **CVE scanning on resolved coordinates is impossible in this sandbox — re-probed first-hand this iteration:**  
  
| Probe | Result |  
| --- | --- |  
| `https://api.osv.dev/v1/query` | `000` (unreachable) |  
| `https://services.nvd.nist.gov/rest/json/cves/2.0` | `000` (unreachable) |  
| `https://repo.maven.apache.org/maven2/` | `200` |  
| `trivy` / `grype` / `osv-scanner` / `dependency-check` / `dependency-check.sh` / `snyk` | **all 6 ABSENT** (`command -v`) |  
  
- 🎯 **Run the scan in CI against the *resolved* coordinates** (`mvn dependency:list`), never the declared ones. This is the **only** material validation gap left.  
- 🔁 **Re-run the toolkit's post-verification step.** Harness-owned; `post_verification: "not_started"`, and the toolkit Spring assertion has never been emitted for this run (§1a).  
  
### 6.3 🔭 Validation recommended before release  
  
- ✅ **Cold-repository rebuild: DONE** (§4.4). CI should own it as a standing gate, but it is **not** an open gap.  
- 🧵 **Add a CI assertion that the build reports `Tests run: 12`.** Guards the fragile Groovy/Surefire wiring (§4.3), which can regress silently while the build stays green. ⚠️ **Cannot be actioned in-repo — the repository contains no CI configuration at all** (re-verified by `find` for `Jenkinsfile*`, `buildspec*`, `*.yml`, `*.yaml`, `.github`, `.travis*`, `.gitlab-ci*` → zero hits). Inventing a pipeline would be new scope, so this stays a **CI-owner item**.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither route depends on it, but no test can prove what external callers send.  
- 📅 **`@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>`** binds via `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. **Positively confirmed working** — the `If-Modified-Since` specs pass. Still one deprecation-for-removal from breaking; `Optional<Instant>` would remove the exposure. Left alone as a behaviour change outside upgrade scope.  
- 🧵 **`spring.threads.virtual.enabled=true` deliberately NOT enabled** for this blocking, download-heavy workload: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first. ✅ Confirmed absent.  
  
### 6.4 📦 Fat-jar packaging — ordering constraint  
  
- ℹ️ `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar (`target/download-server-0.0.1-SNAPSHOT.jar`, **14 463 bytes**). This matches the original build and was left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect, not fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with fat-jar packaging, never after.**  
  
### 6.5 📌 Pin to watch — Spock vs. JUnit Platform major  
  
- ⚠️ Spock `2.5-groovy-5.0` is published against `junit-bom:5.14.x` but runs here on Boot-managed **JUnit 6.0.3** — a platform major it was not compiled against. All 12 specs pass, but neither project certifies the pairing.  
- 🆕 **`spock-core:2.5-groovy-6.0` is the current Central `<release>` — deliberately NOT adopted.** Its POM requires **`org.apache.groovy:groovy` 6.0.0**, while the Boot 4.0.10 BOM manages Groovy **5.0.8**; adopting it would run Spock compiled against Groovy 6 on a Groovy 5 runtime — a **major-version mismatch**. It also still pins `junit-bom` **5.14.4**, so it brings **no Platform 6 support** — the thing this item is actually waiting for.  
- ⚠️ **A future iteration that bumps `spock.version` to `2.5-groovy-6.0` on the strength of "it is the newest release" will break the test suite.** The classifier selects the **Groovy** line, which must track whatever Groovy the Boot BOM manages.  
- 🚫 Do **not** react by pinning `junit-jupiter.version` back to 5.x — that drags `spring-test` 7.0.11 off its own tested platform. ✅ Confirmed no junit version/BOM pin exists.  
  
### 6.6 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — architecture, not migration. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.web.filter` package purely to reach a `protected` method. Promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Pruning the redundant `org.springframework:*` declarations — 7 of the 9 are removable.** XML-parsed: exactly **9** declarations, **0** duplicates. ⚠️ **`spring-context-support` must stay** and **`spring-test` must stay** (excluded from `spring-boot-starter-test`). Purely cosmetic — **an iteration that prunes all 9 will break the build.**  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`**, so the `**/*Spec.java` Surefire include reads as obvious rather than arbitrary (§4.3).  
- 🧹 **`commons-codec` is declared but unused** — all hashing goes through Guava. Removal candidate, but BOM-managed at 1.19.0 so not stale.  
- 🧹 **Delete the unused `Integer temp`** local in `MainApplication.main` — dead in the original, correctly de-deprecated by the recipe to `Integer.valueOf("1234")`, still pointless.  
- 🆕 **Maven wrapper pins 3.9.8 while the harness builds with system Maven 3.9.16 — deliberately NOT bumped.** 3.9.8 is the same 3.9 line, builds on JDK 25, and carries the `maven-default-http-blocker` that §4.2's milestone-repo removal relies on. The harness never invokes the wrapper, so a bump could not be build-verified. ✅ `mvnw`, `mvnw.cmd` and `.mvn/wrapper/maven-wrapper.properties` verified **byte-identical by md5 to pre-upgrade `73556be`**.  
- 🤖 **Re-index CodeKB for this module** — unavailable for the **twelfth** consecutive iteration, so the prompt's mandated `search_components` call is impossible to satisfy.  
  
### 6.7 ⬆️ Spring Boot line  
  
- 📍 On **4.0.10**. **Re-probed against Central this iteration:** `4.0.10` → **200**, `4.0.11` → **404**, `4.0.12` → **404**. Still the latest patch of the selected track, mapping to Spring Framework 7.0, and it resolves from a cold repository (§4.4).  
- 📈 Moving up a line was **deliberately not done**: the 4.0 line builds, is internally consistent, and standing guidance is to avoid gratuitous bumps. Revisit if 4.0 leaves support or if §6.2's CVE scan forces it.  
- ℹ️ `maven-compiler-plugin`'s newest Central `<release>` is a `4.0.0-beta`. **Deliberately not adopted** — 3.16.0 is the newest stable; a beta plugin has no place in a production build.  
  
### 6.8 ⚠️ Measurement traps for future iterations  
  
Each time a quick one-liner appeared to refute an inherited claim, **the inherited claim was right and the one-liner was wrong.** Parse structure, not line proximity.  
  
- 🚨 **Do not write "re-confirmed this iteration" for a check you inherited.** Run it, then claim it. This report's **first draft** marked two checks as inherited — the bytecode namespace level and §6.2's scanner/advisory probes. On the compliance re-audit **both were actually executed** and both came back exactly as the inherited text said. ✅ Every claim in the final report is first-hand. Honest labelling is the minimum; *running it* is what the rule asks for.  
- 🚨 **Run the playbook's diff check UNSCOPED as well as scoped.** `git diff <sha> -- pom.xml src/` being empty does not prove the tree matches `<sha>` — a stray file outside those paths would hide. The unscoped `git diff <sha>` was also empty this iteration, which is the real guarantee.  
- 🚨 **Scope the effective-POM walk to `<dependencyManagement>`.** An `ElementTree.iter('dependency')` over the *whole* effective POM returns **1779** and reports `commons-io`, `guava` and both `spock-*` as "managed" at exactly their declared values — because the module's own 4 pinned `<dependencies>` leak into the walk. The conclusion flips to "these pins are redundant overrides, delete them", which would **break resolution**. The correct count is **1774**.  
- 🚨 **Do not compare the `dependency:list` digest unless the extraction pipeline is identical.** Adding a `sed 's/ --.*//'` to strip the `-- module …` suffix changes the digest to `646286386aa434dff6055e0147734b3d` and makes the tree look like it drifted. The canonical pipeline **keeps the suffix** and yields **`6223a195e42060665972fc05985e9a93`**.  
- 🚨 **The `code-upgrade.log` grows while you read it.** It was **1522** lines when this report was written; earlier reports cite 1288, 1712, 1087, 1160, 1317, 1493 and 1714 for the same file — each was correct when written. **Only the toolkit region (1–257) is fixed; any citation past 258 is unstable.**  
- 🚨 **`grep 'Estimate time saved\|javax\|effective Spring' code-upgrade.log` hits the Claude transcript too.** This iteration `Estimate time saved` matched at `:100` and `:246` (real toolkit output) **and** at `:645–646`, which is the prior report's text echoed into the transcript. Likewise the only `Verified: effective Spring` / `still < 5.3` hits in the whole file are at `:484–485` — the prior report's own evidence table, **not** a toolkit assertion (§1a). **Restrict toolkit claims to lines 1–257.**  
- 🚨 **Do NOT decide "is this artifact BOM-managed?" by reading `spring-boot-dependencies-4.0.10.pom`.** Its own `<dependencyManagement>` holds **631** direct entries and **omits `spring-core` and `org.apache.groovy:groovy`**, because the Boot BOM *imports* `spring-framework-bom` / `groovy-bom` instead of listing their artifacts. The naive read concludes those are unmanaged and invites adding a pin — the exact opposite of the rule. **Use `mvn help:effective-pom`**, scoped as above.  
- 🚨 **"Newest `<release>` on Central" is NOT sufficient grounds to bump a classifier-bearing artifact** (§6.5).  
- 🚨 **`cmp`, `diff` and `strings` are all absent from this sandbox** — verified by `command -v` this iteration. The idiom `cmp -s A B && echo same || echo differ` prints **"differ" for two identical files** because the missing binary exits non-zero into the `||` branch. **Compare `md5sum` digests instead** (§4.6).  
- 🚨 **`SourcesFileResults.csv` and `DependenciesInUse.csv` start with `#`-prefixed table-metadata lines.** Feeding the raw file to `csv.DictReader` makes the first comment line the header row and every lookup fails. **Filter `#` lines before parsing.**  
- 🚨 **`estimatedTimeSaving` is column 5 of `SourcesFileResults.csv`, not the last.** The last is `cycle` (almost always `1`), so `awk -F, '$NF>0'` returns **279/505** instead of the correct **12/30**. Parse by header name — the real header is `sourcePath, afterSourcePath, parentRecipe, recipe, estimatedTimeSaving, cycle`.  
- 🚨 **The stats CSVs are prefixed with their full table class name on disk** — e.g. `org.openrewrite.maven.table.DependenciesInUse.csv`. A glob for `*/DependenciesInUse.csv` **silently matches nothing**; it also lives only under the phase-2 stats directory, not phase 1.  
- 🚨 **Do not count `org.springframework:*` declarations with `grep -A1 '<groupId>org.springframework</groupId>'`.** It returns **10** artifactIds and appears to show a duplicate `spring-test`. The tenth hit is the `<exclusion>` nested inside `spring-boot-starter-test`. **XML-parsed count is 9, no duplicate.**  
- 🚨 **`grep -nE 'http://' pom.xml` returns 2 hits that are NOT repositories** — the POM XML-schema namespace declarations on lines 1–2. `<repositories>` is absent entirely.  
- 🚨 **`grep -n 'codehaus' pom.xml` returns 1 hit that is NOT stale** — `org.codehaus.gmavenplus`, the Groovy compiler plugin's groupId. Probe for `codehaus.groovy` instead.  
- 🚨 **The `sun.misc.Unsafe` warnings in the log are OpenRewrite's, not the application's** — Caffeine 2.9.3 from the rewrite plugin's own classpath (log:46–49, :158–161).  
- 🚨 **The Surefire class name and the test file name differ.** The build reports `in …DownloadControllerSpec` but the file on disk is `DownloadControllerTest.groovy`. Searching for a `*Spec.groovy` file to verify the suite exists will wrongly conclude it is missing (§4.3).  
- 🚨 **`cd` does not persist between tool calls in this harness** — the shell resets to `/data/code`. Chain `cd X && cmd` in a single invocation, or use absolute paths.  
  
---  
  
## ✅ Verification Results  
  
| Check | Result |  
| --- | --- |  
| `mvn -B clean install` (Corretto 25.0.5.1) | ✅ **BUILD SUCCESS** (4+ runs this iteration — warm and cold) |  
| Build from **empty local Maven repository** | ✅ **BUILD SUCCESS** (0 jars before → 201 jars populated) |  
| Cold vs. warm dependency resolution | ✅ **identical** — 92 deps, md5 `6223a195e42060665972fc05985e9a93` (matches iterations 75–80) |  
| Compilation errors | ✅ **0** (none encountered; recovered state compiled clean first attempt) |  
| Maven `[WARNING]` / `[ERROR]` lines | ✅ **0** / **0** (warm *and* cold) |  
| Deprecation warnings | ✅ **0** (baseline had 2) |  
| Malformed-model warning (duplicate `spring-test`) | ✅ **0** (baseline had it, log:5 / :115) |  
| Main / test sources compiled | ✅ 8 Java + 3 Java at `javac [debug parameters release 25]`, 1 Groovy at bytecode 25 (`Compiled 1 file.`) |  
| Tests | ✅ **12 run, 0 failures, 0 errors, 0 skipped** — warm and cold (this iteration's `initial-build.log` has **0** `Tests run` lines) |  
| Tests deleted / disabled / weakened | ✅ **none** — all 4 real test files **byte-identical by md5** to pre-upgrade `73556be`; inventory 5 → 5; **0** hits for each of 10 skip/ignore/exclude markers |  
| Effective Spring Framework | ✅ **7.0.11** across **all 9** artifacts (`dependency:list` cold + warm, plus applied-recipe evidence; **toolkit assertion never emitted**, §1a) |  
| Effective Spring Boot | ✅ **4.0.10** parent (XML-parsed) — re-probed as latest 4.0 patch (4.0.11/4.0.12 → 404) |  
| `java.version` property | ✅ **25** |  
| `javax.*` / `jakarta.*` references in `src/` | ✅ **0 hits of either** — imports, FQNs and XML descriptors all clean |  
| Java EE `javax.*` artifacts in resolved tree | ✅ **none** — jakarta-only |  
| Namespace at **bytecode** level (3rd level) | ✅ `ShallowEtagHeaderFilter.class` from `spring-web-7.0.11.jar`: **0 `javax/servlet`**, **6 `jakarta/servlet`** |  
| Mixed javax/jakarta artifacts | ✅ **none** — `tools.jackson.core` 3.1.8 + exactly **one** `com.fasterxml` artifact (`jackson-annotations:2.21`), by-design |  
| JUnit 4 / cglib / `org.codehaus.groovy` / `groovy-all` / `xml-apis` in tree | ✅ **none** — JUnit 6.0.3, byte-buddy 1.17.8, `org.apache.groovy:groovy` 5.0.8, Mockito 5.20.0 |  
| Explicit versions on BOM-managed coordinates | ✅ **none** — proven against the **1774-entry flattened** effective `dependencyManagement` (correctly scoped, §6.8): all 4 pins genuinely **NOT MANAGED**; local `<dependencyManagement>` **absent** |  
| Version-less declarations all resolve from a BOM | ✅ all **15** — 9 spring-* → **7.0.11**, 3 boot starters → **4.0.10**, groovy → **5.0.8**, commons-codec → **1.19.0**, jakarta.servlet-api → **6.1.0** |  
| Declared dependencies / `org.springframework:*` | ✅ **19** total, of which **9** spring with **0 duplicates**; `spring-context-support` and `spring-test` both retained |  
| Pinned versions are current on Central | ✅ `commons-io` **2.22.0** and `guava` **33.8.0-jre** are each the published `<release>`; bare `33.8.0` → **404**, confirmed non-existent |  
| Newest Spock (`2.5-groovy-6.0`) correctly NOT adopted (§6.5) | ✅ requires Groovy **6.0.0** vs BOM-managed **5.0.8**, and still pins `junit-bom` **5.14.4** — no Platform 6 gain |  
| Stale pom markers (`spring.version`, `repo.spring.io`, `RELEASE`, `cglib`, `codehaus.groovy`, `groovy-all`) | ✅ **0 hits each** |  
| `<repositories>` / `<dependencyManagement>` elements | ✅ **both absent entirely** (XML-parsed) |  
| Surefire `**/*Spec.java` include + gmavenplus `compileTests` (§4.3 fragile) | ✅ **both present** |  
| `junit-bom` / `junit-jupiter.version` pin (§6.5 must NOT exist) | ✅ **none** |  
| `spring-boot-maven-plugin` / `repackage` (§6.4 must NOT be added) | ✅ **absent** |  
| `maven-compiler-plugin` 4.0.0-beta (§6.7 must NOT be adopted) | ✅ **not adopted** — stable 3.16.0 |  
| `spring.threads.virtual.enabled` (§6.3 must stay off) | ✅ **absent** |  
| Recipe source changes preserved on top of the recovery | ✅ `MainApplication` holds `Integer.valueOf("1234")`; `DownloadController` has **0** `@Autowired` |  
| Recipe data tables vs iteration 80 | ✅ **byte-identical** — `DependenciesInUse.csv` md5 `09d5dcfe…`, `ExplainDependenciesInUse.csv` md5 `8d866b50…` (confirms the reset baseline) |  
| `.mvn/` · `mvnw` · `mvnw.cmd` (§6.6 must stay untouched) | ✅ **byte-identical by md5 to pre-upgrade `73556be`** |  
| `cmp` / `diff` / `strings` availability (§6.8) | ⛔ **all three ABSENT** (`command -v`); md5 used as substitute |  
| CVE scanners / advisory DBs (re-probed first-hand) | ⛔ all 6 scanners **absent**; OSV `000`, NVD `000`, Central `200` — CI-owner gap (§6.2) |  
| CI configuration present (§6.3) | ✅ **none exists** — verified by `find` |  
| Fabricated / unresolvable coordinates | ✅ **none** — proven by the cold-repo build and Central metadata |  
| Logback configuration errors | ✅ **0** (formatted `TRACE`/`DEBUG` output confirmed in the test run) |  
| Working-tree change set | ✅ exactly **6** files, all expected; residual diff vs `62b761e` **empty — scoped AND unscoped** |  
| Artifact produced | ✅ `target/download-server-0.0.1-SNAPSHOT.jar` (**14 463 bytes**) |  
| CodeKB availability | ⛔ **unavailable, 12th consecutive iteration** — no `mcp__codekb__*` tools exposed |  
  
ℹ️ **Changes are left uncommitted in the working tree** for the harness's commit / PR step, matching the pattern that produced PRs for iterations 70–80.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 16 minute(s)
- ⏳ Estimated time saved: 17 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 5.164519  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
