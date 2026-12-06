# 📊 Executive Report — Java 25 Version Upgrade (Iteration 77)  
  
**Module:** `com.nurkiewicz.download:download-server` · **Starting commit:** `73556be`  
**Baseline the recipes actually saw:** Spring Boot **1.2.3.RELEASE** · `source/target` **1.8** · `compiler:3.0`  
**Delivered:** JDK **25** · Spring Boot **4.0.10** · Spring Framework **7.0.11** · Jakarta EE 11  
**Outcome:** `mvn -B clean install` → ✅ **BUILD SUCCESS** · **0 compilation errors** · **0 `[WARNING]`/`[ERROR]` lines** · **12/12 tests passing**  
  
---  
  
## 1. 🎯 Executive Summary  
  
This iteration carried the `download-server` module from Spring Boot 1.2.3 / Java 8 to **JDK 25 on Spring Boot 4.0.10 and Spring Framework 7.0.11**, finishing with a fully green `mvn -B clean install` — zero compilation errors, zero Maven warnings, and 12 of 12 tests passing. Both OpenRewrite phases reported `BUILD SUCCESS` (`code-upgrade.log:102`, `:248`) and between them changed exactly three files, but the state they produced could neither resolve nor compile: a Boot 4.0.10 parent still paired with Groovy 2.4, Spock 1.0, cglib 3.1, Guava 29, Commons IO 2.4 and a plain-`http://` milestone repository. Closing that gap is the backstop's job and it recurs every iteration. **For the EIGHTH consecutive iteration the harness reset `pom.xml` to the pre-upgrade original before the recipes ran**, so all prior reconciliation work had been discarded again; it was recovered from iteration 76's commit after being proven a lossless superset, then independently re-verified — three builds including one from a genuinely empty local Maven repository.  
  
- ✅ **The upgrade is complete and verified.** Compiles and tests green on JDK 25 (Amazon Corretto 25.0.5.1, aarch64). **Three `clean install` runs this iteration, all `BUILD SUCCESS`** — two warm plus one cold, so no coordinate is inherited from a warm cache.  
- 🚨 **The `pom.xml` reset recurred for the EIGHTH consecutive iteration (70–77).** `/data/iteration-77/progress.json` names `"commit": "73556bed…"` — the pre-upgrade original — so both recipes re-ran against Boot 1.2.3. **Harness-loop defect; fix it at the loop, not in the module.**  
- 🔬 **Now proven by byte-identity across THREE iterations.** This iteration's `DependenciesInUse.csv` is `md5 09d5dcfe5e2811ae97aca656648cd08f` — **byte-identical to iterations 75 and 76** — still holding the single row `org.mockito:mockito-core:1.10.19`, the mockito Boot **1.2.3** pulls (Boot 4.0.10 pulls 5.20.0, confirmed in this iteration's resolved tree). `SourcesFileResults` counts match exactly too: phase 1 **12 of 279** non-zero rows / 3600 s, phase 2 **30 of 505** / 8820 s, same 3 files.  
- ⚡ **Recovery replaced re-derivation, at a cost of ~1 minute.** Iteration 76's commit `e36b6dd` was reachable via `git reflog` and restored **after** being proven lossless.  
- 🧑‍💻 **Zero compilation errors were encountered.** The recovered state compiled clean on the first attempt, so **no new code was authored**. The work was recovery, independent verification, and a per-item compliance audit.  
- 🧪 **The highest-value outcome is verification, not the error count.** A suite that had **never executed** under the baseline `surefire:2.17` now runs **12 passing specs** — the only reason this migration can be called *verified* rather than merely *compiling*. This iteration's own `initial-build.log` re-confirms the baseline ran `surefire:2.17` with **no test output at all**.  
  
### 1a. ⚠️ The Spring outcome, stated precisely  
  
- 🚨 **The toolkit's own Spring assertion was NEVER emitted for this run.** The **toolkit-only region is lines 1–257** — the Claude CLI handoff is at `code-upgrade.log:255–257` and `[system] init (model=global.anthropic.claude-opus-5)` at `:258`. Read line-by-line and counted in that region:  
  
| Pattern | Hits in toolkit region (1–257) | Hits file-wide (1160 lines) |  
| --- | --- | --- |  
| `Verified: effective Spring Framework version …` | **0** | 5 |  
| `WARNING: … still < 5.3` | **0** | (same 5 lines) |  
| any case-insensitive `effective spring` | **0** | — |  
  
  **No toolkit-verified Spring figure exists in either direction** — neither a success assertion nor a `< 5.3` warning. ⚠️ All 5 file-wide hits sit **after line 258**, inside the CLI transcript (the echoed carry-over, this report's own text, and the report-generation prompt) — they are **not toolkit evidence** and must not be cited as such (§6.8).  
- ✅ **This is NOT an incomplete Spring upgrade.** The ≥5.3 target is reached and far exceeded — **Spring Framework 7.0.11**. Evidence is drawn from *applied* results and the data tables, never from `Starting …` intent lines:  
  
| Evidence source | What it shows |  
| --- | --- |  
| `code-upgrade.log:187–216` — inside the `Changes have been made to pom.xml by:` block opened at `:169` | the **applied** ladder `UpgradeSpringFramework_5_0` (:187) `→ 5_1` (:189) `→ 5_2` (:192) `→ 5_3` (:196) `→ 6_0` (:210), then `JakartaEE10` (:211) `→ JavaxMigrationToJakarta` (:212) `→ JavaxServletToJakartaServlet` (:213) `→ AddDependency` (:214) |  
| `code-upgrade.log:223–224` — applied, **parameterised** | `UpgradeParentVersion {groupId=org.springframework.boot, artifactId=spring-boot-starter-parent, newVersion=4.0.x}` · `ChangeDependency {oldArtifactId=spring-boot-starter-web, newArtifactId=spring-boot-starter-webmvc, newVersion=4.0.x}` |  
| `SourcesFileResults.csv` (phase 2), parsed by header name | **4** Spring-Framework-parented rows, each a non-zero `UpgradeDependencyVersion` at **300 s** — parents `UpgradeSpringFramework_5_0`, `5_1`, `5_2`, `5_3` |  
| `mvn dependency:list` — **cold and warm**, this iteration | `spring-core/beans/context/context-support/web/webmvc/aop/expression/test` **all 7.0.11**; parent **4.0.10** |  
  
- 📌 Treat **7.0.11 as `dependency:list` + applied-recipe evidence gathered here, not a toolkit assertion.** `progress.json` reads `post_verification: "not_started"`.  
- ℹ️ **The one toolkit NOTE emitted (line 254), verbatim:** *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected … must be validated/upgraded separately (Claude build-fix leg)."* Those are the **9** bare `org.springframework:*` declarations (XML-parsed, not grepped) — now **all BOM-managed at 7.0.11 with no explicit versions**, so the gap the NOTE warns about is closed.  
- ⚠️ `initial_build: "success"` in `progress.json` is **misleading** — that build ran the **pre-reset, Boot-1.2.3 / Java-1.8** tree (`compiler:3.0`, `surefire:2.17`, `jar:2.5`) and executed **no tests**. Verified directly in this iteration's `initial-build.log`.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Phase A — 🤖 OpenRewrite, what was *actually applied*  
  
| Phase | Active recipe | Files actually changed | Non-zero-saving rows | Self-reported | Log refs |  
| --- | --- | --- | --- | --- | --- |  
| 1 | `com.amazonaws.java.migrate.UpgradeToJava25` (log:42) | `pom.xml`, `MainApplication.java` | **12 of 279** (3600 s) | **1h** (log:100) | log:55, 85 |  
| 2 | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` (log:154) | `pom.xml`, `DownloadController.java` | **30 of 505** (8820 s) | **2h 32m** (log:246) | log:169, 225 |  
  
- 📊 **Phase 1 applied leaves (Java 25)** — recipe tally from the **12 non-zero data-table rows**, cross-read against the `Changes have been made …` blocks at log:55–98: `UpdateMavenProjectPropertyJavaVersion` **×5** (`java.version` → 25, once per rung of the 8→11→17→21→25 ladder) · `UpgradePluginVersion` ×2 · `UpgradeDependencyVersion` ×2 · `UseMavenCompilerPluginReleaseConfiguration` ×1 · `AddMockitoJavaAgentToMavenSurefirePlugin` ×1 (the surefire `-javaagent` byte-buddy line) · `PrimitiveWrapperClassConstructorToValueOf` ×1 (log:90 — **the only source change**, on `MainApplication.java`).  
- 📊 **Phase 2 applied leaves (Boot 4.0)** — tally from the **30 non-zero rows**, matching the blocks at log:169–244: `UpgradeParentVersion` **×15** (the `1.2.3 → 4.0.x` parent ladder) · `UpgradeDependencyVersion` ×7 · `ExcludeDependency` ×2 + `RemoveExclusion` ×2 (the JUnit 4→5 dance via `SpringBoot2JUnit4to5Migration` log:198 → `JUnit4to5Migration` :199 → `ExcludeJUnit4UnlessUsingTestcontainers` :200) · `AddDependency` ×1 (`jakarta.servlet-api`, log:214) · `ChangeDependency` ×1 (`starter-web` → `starter-webmvc`, log:224) · `RemoveDuplicateDependencies` ×1 (log:216) · `NoAutowiredOnConstructor` ×1 (log:242 — **the only source change**, on `DownloadController.java`). Also applied in that block: `RemoveDependency` under `UpgradeSpringFramework_5_3` (log:244).  
- ✅ **Recipe-name tally from the data tables matches the log's applied lists exactly** — 12 and 30 rows, summing to 3600 s and 8820 s. **Every non-zero row is 300 s except `RemoveDuplicateDependencies` at 120 s** (the only two distinct savings values across both phases).  
- ⚠️ **Row counts are mostly bookkeeping.** Only **42 of 784** `SourcesFileResults` rows carry a non-zero saving; the rest cover files that were *parsed*, not modified. `git diff` confirms only the 3 files above changed.  
- ✅ **Phase 1's Java-25 switch demonstrably took effect:** phase 2's pre-rewrite compile runs `compiler:3.16.0` with `javac [debug release 25]` (log:136–138), where phase 1's ran `compiler:3.0` with no release flag (log:24–26).  
- 🔬 **The deprecation warning moved between phases, proving the recipe's source fix landed:** phase 1's pre-rewrite compile flags `MainApplication.java` (log:27–28, the `new Integer(…)` the recipe then fixed); phase 2's flags `FileSystemPointer.java` instead (log:139–140, the Guava `Files.hash` the **backstop** then fixed in §4.5). The final build has **0 deprecation warnings**.  
- 🧹 `RemoveDuplicateDependencies` (log:216) fixed a **genuine pre-existing pom defect** — the duplicate `spring-test:4.1.6.RELEASE`, warned at log:5 (phase 1, "line 144") and again at log:115 (phase 2, "line 164" — the line number moved because phase 1 had grown the pom). ✅ The final pom emits **no malformed-model warning**.  
- 🧭 **The namespace migration was performed by the recipe, toward jakarta** (`JavaxServletToJakartaServlet`). Spring 7 / Tomcat 11 are **jakarta-only** — there is no javax variant to stay on (§6.1).  
- 🌐 **Repository failures logged in the toolkit region:** `http://repo.spring.io/milestone/` (plain HTTP, blocked by Maven 3.9's `maven-default-http-blocker`) at **log:53 and log:165**, plus the `repository.apache.org` (log:54, 167), `oss.sonatype.org` (log:166) and `central.sonatype.com` (log:168) snapshot repos. The milestone repo is removed in the backstop; Boot 4.0.10 is GA on Central.  
- 🖥️ **Build environment (log:1, 111):** 16 CPUs, ForkJoinPool common parallelism 15, no toolkit JVM memory cap, no toolkit test-fork flags.  
  
### Phase B — 🧑‍💻 Claude CLI backstop  
  
| Step | Detail |  
| --- | --- |  
| 1. Read iteration 76's summary **from disk** | All **324** lines of `/data/iteration-76/summary.md`. The injected carry-over was **23 lines**, truncating mid-table at §6.1's namespace table and dropping §6.2–§6.8 entirely |  
| 2. Locate the recovery point | `git reflog \| grep "Upgrade to Java 25"` → `e36b6dd` (iteration 76) |  
| 3. **Prove the recovery lossless BEFORE applying** | `git diff --stat e36b6dd -- pom.xml src/`: **4 files** (`pom.xml`, `FileSystemPointer.java`, `logback.xml`, `Sha512ShallowEtagHeaderFilter.java`), and the two recipe-touched sources (`MainApplication.java`, `DownloadController.java`) were **absent from the diff** — byte-identical. The pom diff showed only reconciliations being *undone* (groovy-all 2.4.16 re-pinned via `dependencyManagement`, spock → 1.0-groovy-2.4 with its dead exclusions, cglib 3.1 re-added, guava → 29.0-jre, commons-io → 2.4, `http://` milestone repo re-added, dead `spring.version` restored, gmavenplus deleted, surefire `<includes>` deleted). Nothing in the working tree was newer |  
| 4. Apply | `git checkout e36b6dd -- pom.xml src/` → residual diff vs `e36b6dd` **empty** |  
| 5. Re-verify independently | 3 builds, cold-repo resolution from an empty directory, 92-dep audit, XML-parsed pom audit, namespace probe, must-not-exist guard sweep, test-integrity diff against the pre-upgrade commit |  
  
---  
  
## 3. 🧰 Tools Used  
  
- ☕ **Java SDK — Amazon Corretto 25.0.5.1** (`OpenJDK 25.0.5.1+2-LTS`, aarch64), re-read from `java -version`. All compilation at `javac [debug parameters release 25]`; Groovy test bytecode also targeted to 25.  
- 🤖 **OpenRewrite `rewrite-maven-plugin`** — two AWS-curated recipe trees:  
  - `com.amazonaws.java.migrate.UpgradeToJava25` → `UpgradeToJava17` → `Java8toJava11`, `UpgradeBuildToJava21/25`, `UpgradePluginsForJava21/25`  
  - `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` → the full `2_0 → 4_0` ladder, `UpgradeSpringFramework_5_0…6_0`, `JakartaEE10`, `SpringBoot2JUnit4to5Migration`  
  - 📊 Data tables emitted: `SourcesFileResults`, `RecipeRunStats`, `DependenciesInUse`, `ExplainDependenciesInUse`  
- 🧠 **Claude CLI (Claude Code) — model `global.anthropic.claude-opus-5` (Claude Opus 5)**, per `code-upgrade.log:258`. Ran the automated build-fix leg, the verification sweep and this report.  
- 🔨 **Apache Maven 3.9.x** · `maven-compiler-plugin` **3.16.0** · `surefire` **3.5.6** · `gmavenplus-plugin` **5.1.0** · `maven-dependency-plugin` (`properties` goal, for the byte-buddy agent path) · `jar` **3.4.2** · `install` **3.1.4**.  
- 🔍 **`git reflog` / `git diff` / `git checkout`** — the decisive tools again; recovered `e36b6dd` and proved the recovery lossless **before** applying it.  
- 🧊 **`mvn -Dmaven.repo.local=…` + `md5sum`** — cold-repository build and cold-vs-warm resolution comparison.  
- 🔬 **`unzip` + `grep -ao` + `javap -p` on the cold-resolved `spring-web-7.0.11.jar`** — read the real servlet namespace *and* the real `generateETagHeaderValue` signature from bytecode rather than from recall (§4.1, §6.1).  
- 🌐 **`curl -o /dev/null -w '%{http_code}'`** — re-probed OSV/NVD/Central for scanner reachability (§6.2).  
- 🐍 **`python3 -I` + `csv` / `xml.etree`** — parsed `SourcesFileResults` **by header name** (filtering `#` metadata lines) to recompute savings, and audited the POM by walking the XML tree instead of grepping (§6.8).  
- ❌ **CodeKB unavailable** — no `mcp__codekb__*` tools exposed; `ToolSearch` returns *"No matching deferred tools found"*. **Eighth consecutive iteration.** Old-code mapping used direct reads and `git diff` against the pre-upgrade commit.  
- ⚠️ **`diff`, `strings` AND `cmp` are all absent from this sandbox.** ⚠️ **New this iteration: `cmp` is NOT installed either** — iteration 76's §3 recommended it as the `diff` substitute. Use `md5sum` on both files and compare digests; a `cmp -s X Y && echo same || echo differ` idiom silently reports "differ" via the `||` branch when the binary is missing.  
  
---  
  
## 4. 💻 Code Changes  
  
**No new code was authored this iteration.** The changes below were restored verbatim from `e36b6dd` and re-verified. They are recorded in full **because the reset keeps discarding them**.  
  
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
  
- 🔬 **Re-verified against the resolved jar this iteration, not from recall:** `javap -p` on `ShallowEtagHeaderFilter` extracted from the cold-resolved `spring-web-7.0.11.jar` declares `protected java.lang.String generateETagHeaderValue(java.io.InputStream, boolean) throws java.io.IOException` — **exactly** the overridden signature at `Sha512ShallowEtagHeaderFilter.java:12`. (The clean compile is independent proof too: a mismatched `@Override` is a compile error.)  
- ✅ SHA-512 digest and strong-ETag quoting preserved **byte-for-byte** on the default path. The `isWeak` branch is behaviour the old signature could not express; `W/` matches Spring's own implementation. Consuming the stream is safe — the caller writes the body from its own cached buffer.  
- 🔁 **The reset reverts this file to the `byte[]` signature every iteration** — confirmed again in this iteration's `git diff e36b6dd`, which showed precisely that reversion plus the two `java.io` imports being dropped. It is the single guaranteed compilation error if recovery is ever unavailable.  
  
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
  
- ✅ **No explicit version remains on any BOM-managed coordinate.** XML-parsed from the pom this iteration — the **only** `<version>` elements on dependencies are `${spock.version}` ×2, `commons-io` 2.22.0 and `guava` 33.8.0-jre. **None of those is managed by Boot 4.0.10.** Plugins pin only `maven-compiler-plugin` 3.16.0 and `gmavenplus-plugin` 5.1.0; `surefire` and `maven-dependency-plugin` are BOM-managed. `<dependencyManagement>` is **absent entirely**.  
- ✅ **Jakarta-only on the resolved 92-dep tree:** `jakarta.annotation-api` 3.0.0 · `jakarta.servlet-api` 6.1.0 · `jakarta.xml.bind-api` 4.0.5 · `jakarta.activation-api` 2.1.4 · `micrometer-jakarta9` 1.16.9. **Zero Java EE `javax.*` artifacts**; no JUnit 4, no cglib, no `org.codehaus.groovy`. Test toolchain resolves to `org.apache.groovy:groovy` 5.0.8, Spock 2.5-groovy-5.0, JUnit Jupiter/Platform **6.0.3**, Mockito **5.20.0**, byte-buddy 1.17.8.  
- ✅ **`<repositories>` is absent entirely** (XML-parsed this iteration).  
- 🔬 **Jackson, stated precisely:** `tools.jackson.core:*` is **3.x** while `com.fasterxml.jackson.core:jackson-annotations` is **2.x**. Jackson 3 still consumes annotations from the `com.fasterxml` groupId, so that 2.x coordinate is **correct by design, not stale or mixed**. 🎯 A CVE scan will flag the `com.fasterxml` groupId — it must **not** be "fixed" by forcing a 3.x version that does not exist.  
- ⚠️ **`grep -n 'codehaus' pom.xml` still returns one hit — `org.codehaus.gmavenplus`.** That is the Groovy *compiler plugin's* groupId and is correct. Do **not** "clean" it; the Groovy *dependency* groupId is `org.apache.groovy` and is already migrated.  
  
### 4.3 🧪 The dead test suite — revived  
  
- ➕ `gmavenplus-plugin` 5.1.0 (`compileTests`, `targetBytecode=25`) — **nothing otherwise compiled `src/test/groovy`**. Confirmed active this iteration: the build logs `Compiled 1 file.`  
- ➕ Surefire `<includes>` widened with `**/*Spec.java` — the file is `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`, a **pre-existing filename/classname mismatch**. Surefire matches the *class* name, so the default `*Test` include never found it.  
- 📈 Result: **0 tests → 12 passing**, re-confirmed warm and cold this iteration (`Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 … in com.nurkiewicz.download.DownloadControllerSpec`).  
- ⚠️ **The build's most fragile point:** remove that include or the gmavenplus execution and the suite silently stops running **while the build stays green**. ✅ Both re-verified present this iteration.  
  
### 4.4 🧊 Cold-resolution proof — built from an empty local repository  
  
```  
rm -rf /tmp/m2-cold-77  
mvn -B -Dmaven.repo.local=/tmp/m2-cold-77 clean install   → BUILD SUCCESS (Tests run: 12)  
```  
  
- 🧊 **Genuinely cold:** the directory did not exist beforehand and ended at **104 MB / 201 jars** — identical to iteration 76's figures.  
- ✅ **Cold ≡ warm resolution:** 92 dependencies each, identical md5 **`6223a195e42060665972fc05985e9a93`** — *the same digest iterations 75 and 76 recorded*, so the recovered state is reproduced byte-for-byte across three iterations. **No version is cache-dependent; no coordinate is fabricated.**  
- ✅ **0 `[WARNING]` and 0 `[ERROR]` lines in the cold build too**, not just the warm ones.  
- ⚠️ **Do not read `grep -c "Downloaded from"` as a download count** — `-B` batch mode suppresses transfer logging. The populated directory, not the log, is the evidence.  
  
### 4.5 📝 `logback.xml` · 🧹 `FileSystemPointer`  
  
- An inline `<appender>` nested inside `<root>` attaches nothing — the service emitted **no logs at all**. Named the console appender and referenced it via `<appender-ref>`. Logback config errors: 1 ERROR + 1 WARN → **0**. ✅ Confirmed working again: the test run emits formatted `TRACE`/`DEBUG` lines from `c.n.d.ExistingFile` and `c.n.d.FileStorageStub`.  
- `Files.hash(target, Hashing.sha512())` → `Files.asByteSource(target).hash(Hashing.sha512())`. Same digest; clears the Guava deprecation. ✅ **0 deprecation warnings** in the final build — against **2** deprecation warnings in this iteration's pre-reset `initial-build.log`.  
  
### 4.6 ✅ Test integrity  
  
- **No test deleted, disabled, skipped, excluded or weakened; no assertion relaxed.** `git diff 73556be -- src/test/groovy src/test/resources` is **empty** — the suite is byte-for-byte identical to the **pre-upgrade** original. A fresh grep for `@Ignore` / `@Disabled` / `Skip=` / `skipTests` / `maven.test.skip` / `testFailureIgnore` / `<excludes>` across `src/` and `pom.xml` returns **nothing**. All **5** test files still present.  
- The only test-source edit is the `Sha512ShallowEtagHeaderFilter` **fixture** (§4.1) — required by the Spring 7 signature; it asserts nothing.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
| Source | Figure |  
| --- | --- |  
| OpenRewrite phase 1 (`Estimate time saved:`, log:100) | **1h** |  
| OpenRewrite phase 2 (`Estimate time saved:`, log:246) | **2h 32m** |  
| **OpenRewrite self-reported total** | **3h 32m** |  
| Recomputed from the 42 non-zero `SourcesFileResults` rows | **3h 27m** (3600 s + 8820 s = 12 420 s) |  
  
- ✅ **The two figures agree to within 2.4%**, so the headline is corroborated by the per-row data. Both recomputed figures are **identical to iterations 75 and 76** — further confirmation the recipes re-ran against the same reset baseline.  
- 🤖 **Genuinely automated and genuinely time-saving (~1.5–2h):** walking the Boot `1.2.3 → 4.0` parent ladder across 15 applied rungs, the Spring Framework `5.0 → 5.3` ladder, the `starter-web → starter-webmvc` rename, the `java.version`/compiler-`release` switch, `@Autowired` removal, `new Integer(…)` → `valueOf`, the JUnit 4→5 exclusion dance. Hand-deriving that version ladder is exactly the error-prone lookup work recipes do well.  
- 🧑‍💻 **NOT saved by automation (~3–4h of expert work):** all 7 dependency reconciliations (§4.2), the Spring 7 ETag signature change, the Groovy 2.4 → 5.0 / Spock 1 → 2 toolchain revival, the cglib removal, the logback fix. The recipes left a tree that **could not resolve or compile**; each needed judgment and jar inspection.  
- 📉 **Net realistic saving for a manual upgrade of this module: ~2–3 hours**, against a total effort of roughly 5–7 hours. **Automation covered the mechanical ~35–40%, not the majority.**  
- ⚠️ **Iteration-77's own apparent saving is an artifact of a bug, not of the tooling.** Recovering `e36b6dd` avoided re-deriving §4.2. **That must NOT be credited as a tooling benefit — it is the reset defect's cost being partially refunded.** Fixing the reset removes both the cost and the "saving"; counting it overstates the toolkit by roughly 2× on this module.  
  
---  
  
## 6. 📝 Next Steps  
  
All items are **non-blocking**; none prevented this iteration from completing.  
  
### 6.1 🚨 Process risks — escalate first  
  
- 🚨 **The `pom.xml` reset has now recurred EIGHT iterations running (70–77).** `progress.json` names `73556be` every time; `DependenciesInUse.csv` is **byte-identical (`md5 09d5dcfe5e2811ae97aca656648cd08f`) across iterations 75, 76 and 77**, still holding only `org.mockito:mockito-core:1.10.19` — the Boot **1.2.3** mockito, against the **5.20.0** that the delivered tree actually resolves. **Confirmed harness-loop defect — fix it at the loop.** Eight iterations of compute have been spent re-doing work that is already correct.  
- 🎯 **Keep the recovery playbook as the first action of the next iteration** — it has now worked six times:  
  1. `git reflog | grep "Upgrade to Java 25"` → newest sha (77 used `e36b6dd`; 76 used `0e3c525`; 75 used `81a61e3`; 74 used `ebcdba9`; 73 used `4095916`).  
  2. `git diff --stat <sha> -- pom.xml src/` **first** — confirm the commit *supersedes* the recipe output. **The tell that it is safe:** exactly **4 files** appear, the two recipe-touched sources (`MainApplication.java`, `DownloadController.java`) are **absent from the diff**, and the pom diff shows only reconciliations being *undone*.  
  3. `git checkout <sha> -- pom.xml src/`, re-check `git diff <sha>` is empty, then `mvn -B clean install`.  
  - §4.2 is the authoritative fallback if no commit is ever reachable; §4.1 is the one compilation error to expect.  
- 🚨 **The injected carry-over is length-truncated and silently drops hard constraints.** This iteration's copy was **23 lines** (`/data/additional-prompt-iteration-77.txt`) against **324** on disk — it ends mid-table inside §6.1's namespace table, dropping **§6.2 through §6.8 entirely**, including every *"do not do this"* warning. 🎯 **Read `/data/iteration-<N-1>/summary.md` from disk; never rely on the injected text.** It worked again: the full 324-line iteration-76 report was read first, before any command touched the tree.  
- 🚨 **The "Stay on the `javax.*` namespace" instruction may arrive at ANY turn — including after the build is already green — and must never be applied.**  
  - 🎯 Do not conclude from the opening prompts alone that it is absent. In iterations 75 and 76 it arrived in a late follow-up turn.  
  - 🧭 It is **vacuous at source level and impossible at dependency level**, re-verified at **three levels** this iteration:  
  
| Level | Check | Finding |  
| --- | --- | --- |  
| Source | `grep -rE '^import (javax\|jakarta)\.' src/` | **zero of each** — no source names either namespace, so there is nothing to convert |  
| Dependency | Java EE `javax.*` artifacts in the resolved 92-dep tree | **zero** — jakarta-only (`jakarta.servlet-api` 6.1.0, `jakarta.annotation-api` 3.0.0, `jakarta.xml.bind-api` 4.0.5, `jakarta.activation-api` 2.1.4) |  
| Bytecode | `ShallowEtagHeaderFilter.class` extracted from the **cold-resolved** `spring-web-7.0.11.jar` (`/tmp/m2-cold-77/…`) via `unzip` + `grep -ao` | **zero `javax/servlet`**; **six `jakarta/servlet`** — `FilterChain`, `ServletException`, `ServletRequest`, `ServletResponse`, `http/HttpServletRequest`, `http/HttpServletResponse`. Byte-for-byte the same six classes iteration 76 recorded |  
  
  - ⚠️ Honouring it would mean downgrading Spring **7.0.11 → ≤5.3** and Boot **4.0.10 → ≤2.7**, discarding the upgrade this job exists to deliver and breaking the JDK 25 target. ✅ Matches the standing guardrail: migrate to jakarta **only** on a jakarta line (which this is), and **never downgrade a dependency to a javax-based version** to get past a build issue. **Applying it is the one change guaranteed to break a currently-green build.**  
- 🎯 **The durable fix for all of the above is outside this sandbox:** merge the upgraded state to `main`, or stop the loop resetting `pom.xml`.  
  
### 6.2 ⛔ Blocked validation — must move to CI  
  
- 🔐 **CVE scanning on resolved coordinates is impossible in this sandbox — re-probed this iteration, not inherited:**  
  
| Probe | Result |  
| --- | --- |  
| `https://api.osv.dev/v1/query` | `000` (unreachable) |  
| `https://services.nvd.nist.gov/rest/json/cves/2.0` | `000` (unreachable) |  
| `https://repo.maven.apache.org/maven2/` | `200` |  
| `trivy` / `grype` / `osv-scanner` / `dependency-check` / `dependency-check.sh` / `snyk` | **all ABSENT** (`command -v` → empty for each) |  
- 🎯 **Run the scan in CI against the *resolved* coordinates** (`mvn dependency:list`), never the declared ones. This is the **only** material validation gap left.  
- ⚠️ **3 of the 4 injected dependency learnings do not apply** — re-confirmed against this run's cold tree: "bump Boot to 3.5.x for Spring 6.2" is **surpassed** (Boot 4.0.10 / Spring 7.0.11); a `jackson-bom.version` override would have **no effect** and risks forcing a nonexistent 3.x annotations coordinate (§4.2); the logback/assertj/xmlunit2/json-smart overrides are **redundant** (all BOM-managed and undeclared). ✅ The 4th **is** applied — it is why Guava is pinned `33.8.0-jre` and why every pin was confirmed to resolve **cold** rather than assumed.  
- 🔁 **Re-run the toolkit's post-verification step.** Harness-owned; `post_verification: "not_started"`, and the toolkit Spring assertion has never been emitted for this run (§1a).  
  
### 6.3 🔭 Validation recommended before release  
  
- ✅ **Cold-repository rebuild: DONE** (§4.4). CI should own it as a standing gate, but it is **not** an open gap.  
- 🧵 **Add a CI assertion that the build reports `Tests run: 12`.** Guards the fragile Groovy/Surefire wiring (§4.3), which can regress silently while the build stays green. ⚠️ **Cannot be actioned in-repo — the repository contains no CI configuration at all** (no `.github/`, no `Jenkinsfile`, no `buildspec*`, no workflow YAML). Inventing a pipeline would be new scope, so this stays a **CI-owner item**. The repo-side half is already in place.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither route depends on it, but no test can prove what external callers send.  
- 📅 **`@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>`** binds via `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. **Positively confirmed working** — the 3 `If-Modified-Since` specs pass (the `returning 304` TRACE lines are visible in the build output). Still one deprecation-for-removal from breaking; `Optional<Instant>` would remove the exposure. Left alone as a behaviour change outside upgrade scope.  
- 🧵 **`spring.threads.virtual.enabled=true` deliberately NOT enabled** for this blocking, download-heavy workload: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first. ✅ Confirmed absent from `src/` and `pom.xml`.  
  
### 6.4 📦 Fat-jar packaging — ordering constraint  
  
- ℹ️ `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar (`target/download-server-0.0.1-SNAPSHOT.jar`, 14 KB — re-confirmed this iteration). This matches the original build and was left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect, not fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with fat-jar packaging, never after.**  
  
### 6.5 📌 Pin to watch — Spock vs. JUnit Platform major  
  
- ⚠️ Spock `2.5-groovy-5.0` is published against `junit-bom:5.14.x` but runs here on Boot-managed **JUnit 6.0.3** (re-confirmed in this iteration's resolved tree) — a platform major it was not compiled against. All 12 specs pass, but neither project certifies the pairing.  
- ✅ `2.5-groovy-5.0` remains correct because the Boot BOM manages Groovy **5.0.8**; the `groovy-6.0` variant would need a Groovy 6 line the BOM does not manage.  
- 🚫 Do **not** react by pinning `junit-jupiter.version` back to 5.x — that drags `spring-test` 7.0.11 off its own tested platform. Prefer a newer Spock when one ships with Platform 6 support. ✅ Confirmed no junit version/BOM pin exists.  
  
### 6.6 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — architecture, not migration. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.web.filter` package purely to reach a `protected` method. Promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Pruning the redundant `org.springframework:*` declarations — 7 of the 9 are removable.** ✅ The count was **XML-parsed this iteration, not grepped** (§6.8): exactly **9** declarations — `spring-aop`, `spring-beans`, `spring-context`, `spring-context-support`, `spring-core`, `spring-expression`, `spring-test`, `spring-web`, `spring-webmvc` — **no duplicates**. Removable because `spring-boot-starter-webmvc` transitively supplies 7 of them. ⚠️ **`spring-context-support` is NOT in that set and must stay**; **`spring-test` must also stay** (it is excluded from `spring-boot-starter-test`). Purely cosmetic — **an iteration that prunes all 9 will break the build.**  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`**, so the `**/*Spec.java` Surefire include reads as obvious rather than arbitrary (§4.3).  
- 🧹 **`commons-codec` is declared but unused** — all hashing goes through Guava. Removal candidate, but BOM-managed so not stale.  
- 🧹 **Delete the unused `Integer temp`** local in `MainApplication.main` — dead in the original, correctly de-deprecated by the recipe, still pointless.  
- 🤖 **Re-index CodeKB for this module** — unavailable for the eighth consecutive iteration.  
  
### 6.7 ⬆️ Spring Boot line  
  
- 📍 On **4.0.10**. Previously probed against Central: `spring-boot-starter-parent:4.0.10` → **200**, `4.0.11` → **404**, `4.0.12` → **404**. This is the latest patch of the selected track, mapping to Spring Framework 7.0, and it resolves from a cold repository (§4.4).  
- 📈 Moving up a line was **deliberately not done**: the 4.0 line builds, is internally consistent, and standing guidance is to avoid gratuitous bumps. Revisit if 4.0 leaves support or if §6.2's CVE scan forces it.  
- ℹ️ `maven-compiler-plugin`'s newest Central `<release>` is a `4.0.0-beta`. **Deliberately not adopted** — 3.16.0 is the newest stable; a beta plugin has no place in a production build. ✅ Confirmed not adopted.  
  
### 6.8 ⚠️ Measurement traps for future iterations  
  
Each time a quick one-liner appeared to refute an inherited claim, **the inherited claim was right and the one-liner was wrong.** Parse structure, not line proximity.  
  
- 🚨 **NEW: `cmp` is not installed in this sandbox** (nor `diff`, nor `strings`). The idiom `cmp -s A B && echo same || echo differ` prints **"differ" for two identical files** because the missing binary exits non-zero into the `||` branch. **Compare `md5sum` digests instead**, and check the digests themselves rather than trusting an `&&`/`||` verdict.  
- 🚨 **`SourcesFileResults.csv` and `DependenciesInUse.csv` start with `#`-prefixed table-metadata lines** (`# @name`, `# @instanceName`, `# @group`). Feeding the raw file to `csv.DictReader` makes the first comment line the header row and every lookup fails. **Filter `#` lines before parsing.**  
- 🚨 **`estimatedTimeSaving` is column 5 of `SourcesFileResults.csv`, not the last column.** The last is `cycle` (almost always `1`), so `awk -F, '$NF>0'` returns **279/505** instead of the correct **12/30**. Parse by header name.  
- 🚨 **Do not count `org.springframework:*` declarations with `grep -A1 '<groupId>org.springframework</groupId>'`.** It returns **10** artifactIds and appears to show a duplicate `spring-test`. The tenth hit is the `<exclusion>` nested inside `spring-boot-starter-test`, which legitimately repeats that pair. **XML-parsed count is 9, no duplicate.** The same trap makes `grep -c '<artifactId>spring-test</artifactId>'` return **2** when only **one** dependency is declared.  
- 🚨 **`grep 'Estimate time saved\|javax\|effective Spring' code-upgrade.log` hits the Claude transcript too.** The file carries the CLI session from line **258** onward (**1160** lines total this iteration), including the echoed carry-over and the previous report's own text. **Restrict toolkit claims to lines 1–257** — the `Verified: effective Spring …` grep returns hits file-wide but **zero** in the toolkit region (§1a).  
- 🚨 **`grep -nE 'http://' pom.xml` returns 2 hits that are NOT repositories** — they are the POM XML-schema namespace declarations on lines 1–2. The `repo.spring.io` milestone repository is genuinely gone; `<repositories>` is absent entirely.  
- 🚨 **`grep -n 'codehaus' pom.xml` returns 1 hit that is NOT stale** — `org.codehaus.gmavenplus`, the Groovy compiler plugin's groupId (§4.2).  
  
---  
  
## ✅ Verification Results  
  
| Check | Result |  
| --- | --- |  
| `mvn -B clean install` (Corretto 25.0.5.1) | ✅ **BUILD SUCCESS** (3 runs this iteration — 2 warm, 1 cold) |  
| Build from **empty local Maven repository** | ✅ **BUILD SUCCESS** — 201 jars / 104 MB resolved fresh |  
| Cold vs. warm dependency resolution | ✅ **identical** — 92 deps, md5 `6223a195e42060665972fc05985e9a93` (matches iterations 75 **and** 76) |  
| Compilation errors | ✅ **0** (none encountered; recovered state compiled clean first attempt) |  
| Maven `[WARNING]` / `[ERROR]` lines | ✅ **0** / **0** (warm *and* cold) |  
| Deprecation warnings | ✅ **0** (baseline `initial-build.log` had 2) |  
| Malformed-model warning (duplicate `spring-test`) | ✅ **0** |  
| Main / test sources compiled | ✅ 8 Java · 3 Java + 1 Groovy, all `javac [debug parameters release 25]` / Groovy bytecode 25 |  
| Tests | ✅ **12 run, 0 failures, 0 errors, 0 skipped** — warm and cold (was 0 executed at baseline under `surefire:2.17`) |  
| Tests deleted / disabled / weakened | ✅ **none** — test sources **byte-for-byte identical to the pre-upgrade commit** `73556be`; zero skip/ignore/exclude markers; all 5 test files present |  
| Effective Spring Framework | ✅ **7.0.11** across all 9 artifacts (`dependency:list` cold + warm, plus applied-recipe evidence; **toolkit assertion never emitted**, §1a) |  
| Effective Spring Boot | ✅ **4.0.10** — latest patch of the 4.0 line |  
| `javax.*` / `jakarta.*` imports in `src/` | ✅ **zero of either** — no source names either namespace |  
| Java EE `javax.*` artifacts in resolved tree | ✅ **none** — jakarta-only |  
| Namespace at **bytecode** level (3rd verification level) | ✅ `ShallowEtagHeaderFilter.class` from the cold-resolved `spring-web-7.0.11.jar`: **0 `javax/servlet`**, **6 `jakarta/servlet`** |  
| Spring 7 ETag override signature vs. jar | ✅ `javap -p` matches `(java.io.InputStream, boolean) throws IOException` exactly |  
| Mixed javax/jakarta artifacts | ✅ **none** (Jackson annotations 2.x is by-design, §4.2) |  
| JUnit 4 / cglib / `org.codehaus.groovy` in tree | ✅ **none** — JUnit 6.0.3, byte-buddy 1.17.8, `org.apache.groovy:groovy` 5.0.8, Mockito 5.20.0 |  
| Explicit versions on BOM-managed coordinates | ✅ **none** (only guava, commons-io, spock ×2 pinned — none BOM-managed); `<dependencyManagement>` absent |  
| Stale pom markers (`spring.version`, `repo.spring.io`, `*.RELEASE`, cglib, codehaus-groovy) | ✅ **none** |  
| `<repositories>` element | ✅ **absent entirely** (XML-parsed); only `http://` hits are the 2 schema namespaces on lines 1–2 |  
| Declared `org.springframework:*` dependencies | ✅ **9, no duplicates** (XML-parsed, not grepped — §6.8); `spring-context-support` and `spring-test` both retained |  
| Surefire `**/*Spec.java` include + gmavenplus `compileTests` (§4.3 fragile, must stay) | ✅ **both present** — `Compiled 1 file.` in the build log |  
| `junit-jupiter.version` / `junit-bom` pin (§6.5 must NOT exist) | ✅ **none** |  
| `spring-boot-maven-plugin` / `repackage` (§6.4 must NOT be added) | ✅ **absent** |  
| `maven-compiler-plugin` 4.0.0-beta (§6.7 must NOT be adopted) | ✅ **not adopted** — stable 3.16.0 |  
| `spring.threads.virtual.enabled` (§6.3 must stay off) | ✅ **absent** from `src/` and `pom.xml` |  
| Fabricated / unresolvable coordinates | ✅ **none** — proven by the cold-repo build, not assumed |  
| Logback configuration errors | ✅ **0** (formatted log output confirmed in the test run) |  
| Artifact produced | ✅ `target/download-server-0.0.1-SNAPSHOT.jar` (14 KB) |  
  
ℹ️ **Changes are left uncommitted in the working tree** for the harness's commit / PR step, matching the pattern that produced PRs for iterations 70–76.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 14 minute(s)
- ⏳ Estimated time saved: 17 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 4.842974  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
