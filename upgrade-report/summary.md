# 📊 Executive Report — Java 25 Version Upgrade (Iteration 82)  
  
**Module:** `com.nurkiewicz.download:download-server` · **Starting commit:** `73556be`  
**Baseline the recipes actually saw:** Spring Boot **1.2.3.RELEASE** · `source/target` **1.8** · `compiler:3.0` · `surefire:2.17`  
**Delivered:** JDK **25** · Spring Boot **4.0.10** · Spring Framework **7.0.11** · Jakarta EE 11  
  
> 📐 **Evidence policy.** Every toolkit claim below comes from the `Changes have been made to … by:` blocks and the OpenRewrite `SourcesFileResults` data tables — **never** from `Starting …` intent lines. The **toolkit-only region of `code-upgrade.log` is lines 1–257**; the CLI handoff sits at `:255–257` and `[system] init` at `:258`. The file was **1312** lines when this report was written and grows live, so **any citation past line 258 is CLI transcript, not toolkit output**.  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **The upgrade is complete and the build is green.** `mvn -B clean install` → **BUILD SUCCESS**, **0 compilation errors**, **0 `[WARNING]`**, **0 `[ERROR]`**, **12/12 tests passing** — warm *and* from a cold, empty Maven repository.  
- 🔁 **This iteration was a recovery, not new work.** The harness again reset `pom.xml` and `src/` to the pre-reconciliation state (`progress.json` names `73556be` for the **thirteenth consecutive iteration**, 70–82). The verified state was restored from the previous iteration's commit `ee94389` and re-verified end to end. **No new code was authored; the restored tree compiled clean on the first attempt.**  
- 🤖 **OpenRewrite did the mechanical work in two phases, both `BUILD SUCCESS`:** the Java 25 ladder (1→8→11→17→21→25) and the Spring Boot ladder (1.2 → 2.0 → … → 2.7 → 3.0 → … → 3.5 → 4.0), including `JakartaEE10` namespace migration and `JUnit4to5Migration`.  
- 🧩 **The recipes changed only 3 files; everything else was human-equivalent reconciliation.** Seven dependency decisions no recipe makes (§4.2) were required to get from "recipe output" to "buildable on JDK 25" — plus reviving a test suite that had silently run **zero** tests.  
- ⚠️ **Spring outcome — stated precisely, because the expected assertion is missing.** The toolkit's `Verified: effective Spring Framework version …` / `WARNING: … still < 5.3` line was **never emitted anywhere in the toolkit region (lines 1–257)** — a grep for `effective Spring` / `still < 5.3` across the whole file hits only this report's own text echoed into the CLI transcript. **The Spring upgrade is nevertheless complete, verified independently by dependency resolution:** all **9** `org.springframework:*` artifacts resolve at **7.0.11** and the parent is **4.0.10**. This is **not** an incomplete Spring upgrade — but the evidence is `dependency:list`, **not** the toolkit assertion, and that distinction is deliberate.  
- 📌 **Toolkit note carried forward** (log `:253`): *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected… not upgraded by the Spring Boot recipe and must be validated separately."* ✅ Resolved here — this is a **single-module reactor**, so there is no non-Boot module; the 9 plain `org.springframework:*` declarations are BOM-managed at 7.0.11 and were validated directly (§4.2).  
  
---  
  
## 2. 🔧 Application Changes  
  
### 2.1 📦 Build & dependency configuration (`pom.xml`)  
  
- ⬆️ **Parent:** `spring-boot-starter-parent` **1.2.3.RELEASE → 4.0.10** (recipe `UpgradeParentVersion`, target `4.0.x`).  
- ⬆️ **Java level:** `java.version` property **1.8 → 25**; `maven-compiler-plugin` **3.0 → 3.16.0** and switched from `source`/`target` to the modern **`<release>`** configuration (`UseMavenCompilerPluginReleaseConfiguration`).  
- 🔄 **Starter renamed by recipe:** `spring-boot-starter-web` → **`spring-boot-starter-webmvc`** (`ChangeDependency`, Boot 4 split). ✅ Verified present in the pom and resolving at **4.0.10**.  
- 🧹 **Malformed model fixed.** The baseline emitted a Maven warning — *duplicate declaration of `org.springframework:spring-test`* (log `:5` and `:115`). Now **0 warnings**.  
- 📋 **15 of 19 dependencies are version-less and BOM-managed.** Only the 4 artifacts the BOM genuinely does not manage carry a pin.  
- 🗑️ **Removed:** the plain-HTTP `repo.spring.io/milestone` repository (unreachable — log `:53`, `:165` — and blocked by Maven 3.9), the dead `spring.version` property, the `groovy-all` `dependencyManagement` pin, and `cglib-nodep`.  
  
### 2.2 🧪 Test infrastructure — a suite that was not running  
  
- ➕ **`gmavenplus-plugin` 5.1.0** (`compileTests`, `targetBytecode=25`) — **nothing otherwise compiled `src/test/groovy`**.  
- ➕ **Surefire `<includes>` widened with `**/*Spec.java`** — the file is `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`. Surefire matches the **class** name, so the default `*Test` include never found it.  
- 📈 **Result: 0 tests → 12 passing.** The baseline `initial-build.log` contains **no `Tests run:` line at all**.  
  
### 2.3 📝 Configuration  
  
- 🪵 **`logback.xml`** — an inline `<appender>` nested inside `<root>` attaches nothing, so the service emitted **no logs at all**. Named the console appender and referenced it via `<appender-ref>`. ✅ Confirmed working: the test run emits formatted `TRACE`/`DEBUG` lines from `c.n.d.ExistingFile` and `c.n.d.FileStorageStub`.  
  
### 2.4 ✅ What was deliberately **not** changed  
  
- 🚫 **Business logic untouched.** No controller route, no digest algorithm, no throttling behaviour altered.  
- 🚫 **No test deleted, disabled, skipped, excluded or weakened**; no assertion relaxed (§4.6).  
- 🚫 `spring-boot-maven-plugin` / `repackage` not added (§6.4); virtual threads not enabled (§6.3); Maven wrapper untouched (§6.6).  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version | Role |  
| --- | --- | --- |  
| ☕ **Amazon Corretto JDK** | **25.0.5.1+2-LTS** | Target runtime & compiler. ✅ Verified: emitted class files are **major version 69** |  
| 🔨 **Apache Maven** | 3.9.x (system) | Build, test, dependency resolution. Wrapper pins 3.9.8, deliberately not bumped (§6.6) |  
| 🤖 **OpenRewrite `rewrite-maven-plugin`** | **6.42.0** | Both automated transformation phases |  
| 🪜 **Recipe — phase 1** | `com.amazonaws.java.migrate.UpgradeToJava25` | Java 1→8→11→17→21→25 ladder. **BUILD SUCCESS**, 33.0 s |  
| 🌱 **Recipe — phase 2** | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` | Boot 1.2→2.0→…→2.7→3.0→…→3.5→4.0 ladder, incl. `UpgradeSpringFramework_5_0`…`6_0`, `JakartaEE10`, `JUnit4to5Migration`, `UpgradeApacheHttpClient_5`. **BUILD SUCCESS**, 1 m 03 s |  
| 🧠 **Claude CLI** | **2.1.335 (Claude Code)** — model **`global.anthropic.claude-opus-5`** (**Claude Opus 5**) | Build-fix leg: dependency reconciliation, test-suite revival, recovery of the reset tree, this report |  
| 🗃️ **CodeKB** | ⛔ **unavailable — 13th consecutive iteration** | No `mcp__codekb__*` tools exposed, so the prompt's mandated `search_components` call could not be satisfied |  
| 🔐 **CVE scanners** | ⛔ **all 6 absent** | `trivy`, `grype`, `osv-scanner`, `dependency-check`, `dependency-check.sh`, `snyk` — see §6.2 |  
  
- ℹ️ **The `sun.misc.Unsafe` warnings in the log are OpenRewrite's own**, from Caffeine 2.9.3 on the rewrite plugin's classpath (log `:46–49`, `:158–161`) — **not** the application's.  
  
---  
  
## 4. 💻 Code Changes  
  
**No new code was authored this iteration.** The changes below were restored verbatim from `ee94389` and re-verified. They are recorded in full **because the reset keeps discarding them**.  
  
### 4.1 🤖 What OpenRewrite actually changed — exactly 3 files  
  
Per the authoritative `Changes have been made to … by:` blocks:  
  
| File | Phase | Recipe that applied it | Effect |  
| --- | --- | --- | --- |  
| `pom.xml` | 1 & 2 | `UpdateMavenProjectPropertyJavaVersion`, `UseMavenCompilerPluginReleaseConfiguration`, `UpgradePluginVersion`, `UpgradeDependencyVersion`, `AddMockitoJavaAgentToMavenSurefirePlugin`, `UpgradeParentVersion`, `ChangeDependency`, `ExcludeDependency`, `RemoveExclusion`, `AddDependency`, `RemoveDuplicateDependencies` | Java level, parent, starter rename, jakarta servlet dependency, JUnit 4 exclusion |  
| `MainApplication.java` | 1 | `PrimitiveWrapperClassConstructorToValueOf` | `new Integer("1234")` → **`Integer.valueOf("1234")`**. ✅ Verified present |  
| `DownloadController.java` | 2 | `NoAutowiredOnConstructor` | Redundant `@Autowired` removed from the single constructor. ✅ Verified: **0** `@Autowired` remain |  
  
- 🔬 **Data tables, parsed by header name** (not by column position — see §6.8): phase 1 **12 of 279** rows carry a non-zero `estimatedTimeSaving`; phase 2 **30 of 505**.  
  
### 4.2 🔴 The one compilation error — Spring 7 extension point  
  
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
- 🔬 **Independently proven from Spring's own jar**, not merely from "it compiles": `javap` on `ShallowEtagHeaderFilter.class` inside `spring-web-7.0.11.jar` shows the shipped method **is** `protected String generateETagHeaderValue(java.io.InputStream, boolean) throws java.io.IOException`.  
- 🔁 **The reset reverts this file to the `byte[]` signature every iteration.** It is the single guaranteed compilation error if recovery is ever unavailable.  
  
### 4.3 📦 Dependency reconciliation — the 7 decisions no recipe makes  
  
🎯 **Authoritative fallback record. If no commit is ever reachable in a future iteration, re-derive from here.**  
  
| Coordinate | Recipe output | Reconciled to | Why |  
| --- | --- | --- | --- |  
| `repo.spring.io/milestone` | `http://` | **removed** | Logged unreachable in both phases (log `:53`, `:165`); plain HTTP blocked by Maven 3.9. Boot 4.0.10 is GA on Central |  
| `org.codehaus.groovy:groovy-all` | 2.4.16 + `dependencyManagement` pin | **`org.apache.groovy:groovy`, test scope, BOM-managed 5.0.8** | Groovy 2.4 cannot read class-file v69; groupId moved at Groovy 4. Pin **deleted**, not re-pinned |  
| `spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** (single `spock.version` property) | Spock 1.x is a JUnit 4 runner, Groovy-2.4-only. Its now-dead `groovy-all` / `junit` exclusions dropped |  
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Spock 1.x's mocking backend only; Spock 2 uses byte-buddy. cglib 3.1's bundled ASM cannot parse JDK 25 bytecode — and it was shipping in the jar |  
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | Predates JDK 25. `-jre` classifier retained deliberately — a bare `33.8.0` **404s**, it does not exist |  
| `commons-io` | 2.4 | **2.22.0** | Current Central release; not BOM-managed. `FileUtils.ONE_MB` usage unchanged |  
| `spring.version` property | `4.1.1.RELEASE` | **removed** | Dead since the Boot parent arrived — a stale trap for the next reader |  
  
- 🔬 **Proven against the FLATTENED BOM, scoped strictly to `<dependencyManagement>`** (§6.8 trap): **1774** managed entries. Against that set `commons-io`, `guava`, `spock-core`, `spock-spring` are **NOT MANAGED** → the 4 pins are **REQUIRED, not redundant overrides**. Checked the other direction too: `spring-core` → **7.0.11**, `org.apache.groovy:groovy` → **5.0.8**, `commons-codec` → **1.19.0**, `jakarta.servlet-api` → **6.1.0**, `spring-boot-starter-webmvc` → **4.0.10** are all **MANAGED**. **No coordinate lacks a version source; no BOM-managed coordinate carries an explicit version.**  
- ✅ **XML-parsed** (not grepped): **19** declared dependencies, **4** pinned, **15** version-less; **9** `org.springframework:*` with **0** duplicates; local `<dependencyManagement>` and `<repositories>` **absent entirely**.  
- ✅ **Jakarta-only across the resolved 92-dep tree:** `jakarta.annotation-api` 3.0.0 · `jakarta.servlet-api` 6.1.0 · `jakarta.xml.bind-api` 4.0.5 · `jakarta.activation-api` 2.1.4 · `micrometer-jakarta9` 1.16.9. **Zero Java EE `javax.*` artifacts**; no JUnit 4, no cglib, no `org.codehaus.groovy`, no `xml-apis` split-package jar.  
- 🔬 **Jackson, stated precisely:** `tools.jackson.core:jackson-core` / `:jackson-databind` are **3.1.8**, while **exactly one** `com.fasterxml` artifact is present — `jackson-annotations:2.21`. Jackson 3 still consumes annotations from the `com.fasterxml` groupId, so that 2.x coordinate is **correct by design, not stale or mixed**. 🎯 A CVE scan will flag the `com.fasterxml` groupId — it must **not** be "fixed" by forcing a 3.x version that does not exist.  
  
### 4.4 🧭 Namespace outcome — jakarta, verified at three levels  
  
The recipe ladder ran `JakartaEE10 → JavaxMigrationToJakarta → JavaxServletToJakartaServlet → AddDependency`. All three levels verified **first-hand**:  
  
| Level | Check | Finding |  
| --- | --- | --- |  
| Source | `javax.*` / `jakarta.*` / `xmlns` under `src/` | **0 / 0 / 0 hits** — the module's whole import surface is `java.*`, `com.*`, `org.*`, `spock.*`. Nothing to convert |  
| Dependency | Java EE `javax.*` artifacts in the 92-dep tree | **zero** — jakarta-only |  
| Bytecode | `javap -v -p` on `ShallowEtagHeaderFilter.class` from `spring-web-7.0.11.jar` | **0** lines matching `javax/servlet`, **84** matching `jakarta/servlet` |  
  
- 🚫 **A "stay on `javax.*`" instruction arrived again this iteration and was correctly NOT applied as a downgrade** — it has now arrived in iterations 75–82, always *after* the build was already green. It is **vacuous at source level** (nothing to convert) and **impossible at dependency level** (Boot 4 / Framework 7 is a jakarta-only line). Honouring it by downgrading would break the build and violate the standing "never revert to javax" rule.  
- ⚠️ **Do not compare that `84` against the `6` recorded in iteration 81** — different `javap`/`grep` invocations, both correct (§6.8). The qualitative finding, **zero `javax/servlet`**, is identical.  
  
### 4.5 🧊 Cold-resolution proof — built from an empty local repository  
  
- 🧊 **Genuinely cold:** the repo directory was created empty immediately beforehand (`jars before: 0`) and ended holding **201 jars**. `BUILD SUCCESS`, `Tests run: 12`, **0 `[WARNING]`**, **0 `[ERROR]`**.  
- ✅ **Cold ≡ warm resolution:** 92 dependencies, md5 **`6223a195e42060665972fc05985e9a93`** — *the same digest iterations 75–81 recorded*, so the recovered state reproduces byte-for-byte across **eight** iterations. **No version is cache-dependent; no coordinate is fabricated.**  
  
### 4.6 ✅ Test integrity  
  
**No test deleted, disabled, skipped, excluded or weakened; no assertion relaxed.** Verified **per file by md5 digest** against the pre-upgrade commit `73556be`:  
  
| Test file | vs. `73556be` |  
| --- | --- |  
| `src/test/groovy/…/DownloadControllerTest.groovy` | ✅ **byte-identical** |  
| `src/test/java/…/FileExamples.java` | ✅ **byte-identical** |  
| `src/test/java/…/FileStorageStub.java` | ✅ **byte-identical** |  
| `src/test/resources/download.txt` | ✅ **byte-identical** |  
| `src/test/java/…/Sha512ShallowEtagHeaderFilter.java` | ⚙️ changed — the §4.2 signature fixture only |  
  
- ✅ **File inventory unchanged: 5 before, 5 after.** A sweep across `src/` **and** `pom.xml` for `@Disabled`, `@Ignore`, `assumeTrue`, `Assumptions`, `skipTests`, `maven.test.skip`, `testFailureIgnore` and `<excludes>` returns **0 hits each**.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### 5.1 🤖 Toolkit-reported (OpenRewrite's own figures)  
  
| Phase | Log line | Data-table sum | Non-zero rows |  
| --- | --- | --- | --- |  
| Java 25 ladder | **1h** | 3 600 s = **1.00 h** | 12 of 279 |  
| Spring Boot 4.0 ladder | **2h 32m** | 8 820 s = **2.45 h** | 30 of 505 |  
| **Total** | **≈ 3h 32m** | **12 420 s ≈ 3h 27m** | **42 of 784** |  
  
- ℹ️ The two totals differ by ~5 min because the plugin's headline figure and the per-row table round differently. Both are toolkit-generated; neither is my estimate.  
  
### 5.2 🧠 Work the recipes did **not** cost-account for  
  
OpenRewrite's estimate covers only the **42 rows it changed**. The reconciliation leg is where the real time went:  
  
| Activity | Rough manual equivalent |  
| --- | --- |  
| 📦 The 7 dependency decisions (§4.3) — each needing a Central probe, a JDK-25 compatibility judgement and a BOM-management check | **3–5 h** |  
| 🧪 Diagnosing a test suite that reported success while running **zero** tests (two independent causes: no Groovy compiler, class/file name mismatch) | **2–4 h** |  
| 🔴 The Spring 7 `generateETagHeaderValue` signature change (§4.2) | **0.5–1 h** |  
| 🪵 Diagnosing silently-detached logback appender | **0.5–1 h** |  
| 🔬 Cold-repo + bytecode + BOM-scoped verification | **1–2 h** |  
| **Subtotal** | **≈ 7–13 h** |  
  
- 📈 **Overall estimate: ≈ 11–17 h of engineer time compressed into a ~16-minute automated cycle.**  
- ⚠️ **Honest caveat:** because the harness reset the tree, the *marginal* value of this particular iteration was **recovery, not upgrade** — the figures above describe the upgrade as a whole, achieved across iterations, not work newly performed in iteration 82. **Thirteen iterations of compute have gone into re-doing work that was already correct** (§6.1).  
  
---  
  
## 6. 📋 Next Steps (iteration 83)  
  
All items are **non-blocking**; none prevented this iteration from completing.  
  
> 🚨 **This section is the carry-over payload — reproduced in full on purpose.** The copy injected into the next iteration's prompt is length-truncated and silently drops everything after the first table. An iteration that reads only the injected text loses every *"do not do this"* warning below. **Read this file from disk.**  
  
### 6.1 🚨 Process risks — escalate first  
  
- 🚨 **The `pom.xml` reset has now recurred THIRTEEN iterations running (70–82).** `progress.json` names `73556be` every time; the resolved dependency digest is identical across iterations 75–82. **Confirmed harness-loop defect — fix it at the loop.** No in-iteration work can stop it recurring.  
- 🎯 **Keep the recovery playbook as the first action of the next iteration** — it has now worked **eleven** times:  
  1. `git reflog | grep "Upgrade to Java 25"` → newest sha (82 used `ee94389`; 81 `62b761e`; 80 `4274a33`; 79 `b942ff2`; 78 `b73950f`; 77 `e36b6dd`; 76 `0e3c525`; 75 `81a61e3`).  
  2. `git diff --stat <sha> -- pom.xml src/` **first**. **The tell that it is safe:** exactly **4 files** (`pom.xml`, `FileSystemPointer.java`, `logback.xml`, `Sha512ShallowEtagHeaderFilter.java`), the two recipe-touched sources **absent** from the diff, and the pom diff showing only reconciliations being *undone*.  
  3. `git checkout <sha> -- pom.xml src/`, confirm `git diff <sha>` is empty **both scoped and unscoped**, then `mvn -B clean install`.  
  - §4.3 is the authoritative fallback if no commit is ever reachable; §4.2 is the one compilation error to expect.  
- 🚨 **The injected carry-over is length-truncated and drops hard constraints.** 🎯 **Read `/data/iteration-<N-1>/summary.md` from disk first, every time.** Done this iteration: all 366 lines of iteration 81's report were read before any command touched the tree.  
- 🚨 **The "stay on `javax.*`" instruction will arrive again** (75–82, sometimes twice). It is vacuous and impossible here (§4.4). 🚫 Do **not** satisfy it by downgrading any dependency.  
- 🚨 **The toolkit's Spring verification assertion is never emitted for this run.** Do not report Spring status from a `Verified: effective Spring …` grep — it only matches this report's own text echoed into the transcript. **Use `mvn dependency:list`** (§1).  
  
### 6.2 ⛔ Blocked validation — must move to CI  
  
- 🔐 **CVE scanning on resolved coordinates is impossible in this sandbox — re-probed first-hand:**  
  
| Probe | Result |  
| --- | --- |  
| `https://api.osv.dev/v1/query` | `000` (unreachable) |  
| `https://services.nvd.nist.gov/rest/json/cves/2.0` | `000` (unreachable) |  
| `https://repo.maven.apache.org/maven2/` | `200` |  
| `trivy` / `grype` / `osv-scanner` / `dependency-check` / `dependency-check.sh` / `snyk` | **all 6 ABSENT** (`command -v`) |  
  
- 🎯 **Run the scan in CI against the *resolved* coordinates** (`mvn dependency:list`), never the declared ones. **This is the only material validation gap left.**  
- 🔁 **Re-run the toolkit's post-verification step** — harness-owned; `progress.json` shows `post_verification: "not_started"`.  
  
### 6.3 🔭 Validation recommended before release  
  
- ✅ **Cold-repository rebuild: DONE** (§4.5). CI should own it as a standing gate, but it is **not** an open gap.  
- 🧵 **Add a CI assertion that the build reports `Tests run: 12`.** Guards the fragile Groovy/Surefire wiring (§2.2), which can regress silently while the build stays green. ⚠️ **Cannot be actioned in-repo — the repository contains no CI configuration at all** (re-verified by `find` → zero hits). Inventing a pipeline would be new scope, so this is a **CI-owner item**.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither route depends on it, but no test can prove what external callers send.  
- 📅 **`@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>`** binds via `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. **Positively confirmed working** — the `If-Modified-Since` specs pass. Still one deprecation-for-removal from breaking; `Optional<Instant>` would remove the exposure. Left alone as a behaviour change outside upgrade scope.  
- 🧵 **`spring.threads.virtual.enabled=true` deliberately NOT enabled** for this blocking, download-heavy workload: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first. ✅ Confirmed absent.  
  
### 6.4 📦 Fat-jar packaging — ordering constraint  
  
- ℹ️ `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar (**14 463 bytes**). This matches the original build and was left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect, not fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with fat-jar packaging, never after.**  
  
### 6.5 📌 Pin to watch — Spock vs. JUnit Platform major  
  
- ⚠️ Spock `2.5-groovy-5.0` is published against `junit-bom:5.14.x` but runs here on Boot-managed **JUnit 6.0.3** — a platform major it was not compiled against. All 12 specs pass, but neither project certifies the pairing.  
- 🆕 **`spock-core:2.5-groovy-6.0` is the current Central `<release>` — deliberately NOT adopted.** Its POM requires **`org.apache.groovy:groovy` 6.0.0**, while the Boot 4.0.10 BOM manages Groovy **5.0.8** (re-confirmed MANAGED at 5.0.8); adopting it would run Spock compiled against Groovy 6 on a Groovy 5 runtime — a **major-version mismatch**. It also still pins `junit-bom` **5.14.4**, so it brings **no Platform 6 support** — the thing this item is waiting for.  
- ⚠️ **A future iteration that bumps `spock.version` to `2.5-groovy-6.0` on the strength of "it is the newest release" will break the test suite.** The classifier selects the **Groovy** line, which must track whatever Groovy the Boot BOM manages.  
- 🚫 Do **not** react by pinning `junit-jupiter.version` back to 5.x — that drags `spring-test` 7.0.11 off its own tested platform. ✅ Confirmed no junit version/BOM pin exists.  
  
### 6.6 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — architecture, not migration. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.web.filter` package purely to reach a `protected` method. Promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Pruning the redundant `org.springframework:*` declarations — 7 of the 9 are removable.** XML-parsed: exactly **9**, **0** duplicates. ⚠️ **`spring-context-support` must stay** and **`spring-test` must stay** (the latter is excluded from `spring-boot-starter-test`). Purely cosmetic — **an iteration that prunes all 9 will break the build.**  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`**, so the `**/*Spec.java` Surefire include reads as obvious rather than arbitrary. Not done here because it touches a test file.  
- 🧹 **`commons-codec` is declared but unused** — all hashing goes through Guava. Removal candidate, but BOM-managed at 1.19.0 so not stale.  
- 🧹 **Delete the unused `Integer temp`** local in `MainApplication.main` — dead in the original, correctly de-deprecated by the recipe to `Integer.valueOf("1234")`, still pointless.  
- 🆕 **Maven wrapper pins 3.9.8 — deliberately NOT bumped.** Same 3.9 line, builds on JDK 25, and carries the `maven-default-http-blocker` that §4.3's milestone-repo removal relies on. The harness never invokes the wrapper, so a bump could not be build-verified. ✅ `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` **byte-identical by md5 to `73556be`**.  
- 🤖 **Re-index CodeKB for this module** — unavailable for the **thirteenth** consecutive iteration.  
  
### 6.7 ⬆️ Spring Boot line  
  
- 📍 On **4.0.10**. **Re-probed against Central:** `4.0.10` → **200**, `4.0.11` → **404**, `4.0.12` → **404**. Still the latest patch of the selected track, mapping to Spring Framework 7.0, and it resolves from a cold repository (§4.5).  
- 📈 Moving up a line was **deliberately not done**: the 4.0 line builds, is internally consistent, and standing guidance is to avoid gratuitous bumps. Revisit if 4.0 leaves support or if §6.2's CVE scan forces it.  
- ℹ️ `maven-compiler-plugin`'s newest Central `<release>` is a `4.0.0-beta`. **Deliberately not adopted** — **3.16.0** is the newest stable and is what the pom carries; a beta plugin has no place in a production build.  
  
### 6.8 ⚠️ Measurement traps for future iterations  
  
Each time a quick one-liner appeared to refute an inherited claim, **the inherited claim was right and the one-liner was wrong.** Parse structure, not line proximity.  
  
- 🚨 **Do not write "re-confirmed this iteration" for a check you inherited. Run it, then claim it.** ⚠️ **This trap caught an earlier draft of this very report:** it asserted the namespace was verified "at three levels" when only **source** and **dependency** had actually been run. The re-audit executed the bytecode level and it came back exactly as the inherited text said. The claim was true; **asserting it before running it was still wrong.**  
- 🚨 **Do not compare a numeric count across different extraction pipelines.** Iteration 81 recorded **6** `jakarta/servlet` hits where this iteration's `javap -v -p` pipeline yields **84** — both correct. Likewise, adding `sed 's/ --.*//'` to the `dependency:list` extraction changes the digest to `646286386aa434dff6055e0147734b3d` and makes the tree look drifted. The canonical pipeline **keeps the `-- module` suffix** → **`6223a195e42060665972fc05985e9a93`**.  
- 🚨 **Run the playbook's diff check UNSCOPED as well as scoped.** `git diff <sha> -- pom.xml src/` being empty does not prove the tree matches `<sha>`; a stray file outside those paths would hide. Both were empty this iteration.  
- 🚨 **Scope the effective-POM walk to `<dependencyManagement>`.** An `iter('dependency')` over the *whole* effective POM returns **1779** and reports `commons-io`, `guava` and both `spock-*` as "managed" at exactly their declared values — because the module's own 4 pins leak into the walk. The conclusion flips to "delete these redundant pins", which would **break resolution**. The correct, scoped count is **1774**.  
- 🚨 **Do NOT decide "is this artifact BOM-managed?" by reading `spring-boot-dependencies-4.0.10.pom`.** Its own `<dependencyManagement>` holds **631** direct entries and **omits `spring-core` and `org.apache.groovy:groovy`**, because the Boot BOM *imports* `spring-framework-bom` / `groovy-bom` instead of listing their artifacts. The naive read invites adding a pin — the opposite of the rule. **Use `mvn help:effective-pom`**, scoped as above.  
- 🚨 **`cmp`, `diff` and `strings` are all absent from this sandbox.** The idiom `cmp -s A B && echo same || echo differ` prints **"differ" for two identical files** because the missing binary exits non-zero into the `||` branch. **Compare `md5sum` digests instead.**  
- 🚨 **`code-upgrade.log` grows while you read it.** It was **1312** lines when this report was written; earlier reports cite 1522, 1288, 1712, 1087, 1160, 1317, 1493, 1714 and 761 for the same file — each correct when written. **Only the toolkit region (1–257) is fixed; any citation past 258 is unstable.**  
- 🚨 **`grep 'Estimate time saved\|javax\|effective Spring' code-upgrade.log` hits the Claude transcript too** — the prior report's text gets echoed in and reads like fresh toolkit output. **Restrict toolkit claims to lines 1–257.**  
- 🚨 **"Newest `<release>` on Central" is NOT sufficient grounds to bump a classifier-bearing artifact** (§6.5).  
- 🚨 **`SourcesFileResults.csv` and `DependenciesInUse.csv` start with `#`-prefixed table-metadata lines.** Feeding the raw file to `csv.DictReader` makes the first comment line the header row and every lookup fails. **Filter `#` lines before parsing.**  
- 🚨 **`estimatedTimeSaving` is column 5 of `SourcesFileResults.csv`, not the last.** The last is `cycle` (almost always `1`), so `awk -F, '$NF>0'` returns **279/505** instead of the correct **12/30**. Parse by header name — the real header is `sourcePath, afterSourcePath, parentRecipe, recipe, estimatedTimeSaving, cycle`.  
- 🚨 **The stats CSVs are prefixed with their full table class name on disk** — e.g. `org.openrewrite.maven.table.DependenciesInUse.csv`. A glob for `*/DependenciesInUse.csv` **silently matches nothing**; the dependency tables live only under the phase-2 stats directory.  
- 🚨 **`SourcesFileResults` `sourcePath` lists every file the recipe *scanned*, not only those changed.** It names 13 files; only **3** were actually modified. **The `Changes have been made to …` blocks are authoritative.**  
- 🚨 **Do not count `org.springframework:*` declarations with `grep -A1 '<groupId>org.springframework</groupId>'`.** It returns **10** artifactIds and appears to show a duplicate `spring-test`. The tenth hit is the `<exclusion>` nested inside `spring-boot-starter-test`. **XML-parsed count is 9, no duplicate.**  
- 🚨 **`grep -nE 'http://' pom.xml` returns 2 hits that are NOT repositories** — the POM XML-schema namespace declarations on lines 1–2. `<repositories>` is absent entirely.  
- 🚨 **`grep -n 'codehaus' pom.xml` returns 1 hit that is NOT stale** — `org.codehaus.gmavenplus`, the Groovy compiler plugin's groupId. Probe for `codehaus.groovy` instead (**0 hits**).  
- 🚨 **The `sun.misc.Unsafe` warnings are OpenRewrite's, not the application's** — Caffeine 2.9.3 from the rewrite plugin's own classpath.  
- 🚨 **The Surefire class name and the test file name differ.** The build reports `in …DownloadControllerSpec` but the file on disk is `DownloadControllerTest.groovy`. Searching for a `*Spec.groovy` file to verify the suite exists will wrongly conclude it is missing.  
- 🚨 **`cd` does not persist between tool calls in this harness** — the shell resets to `/data/code`. Chain `cd X && cmd` in one invocation, or use absolute paths.  
  
---  
  
## ✅ Verification Results  
  
Every row was **executed first-hand this iteration**.  
  
| Check | Result |  
| --- | --- |  
| `mvn -B clean install` (Corretto 25.0.5.1) | ✅ **BUILD SUCCESS** — 5 runs, warm and cold |  
| Compilation errors | ✅ **0** — recovered state compiled clean on first attempt |  
| Maven `[WARNING]` / `[ERROR]` lines | ✅ **0** / **0** (warm *and* cold) |  
| Deprecation warnings | ✅ **0** — baseline `initial-build.log` had **2** (`MainApplication.java`) |  
| Malformed-model warning (duplicate `spring-test`) | ✅ **0** — baseline had it at log `:5` / `:115` |  
| Tests | ✅ **12 run, 0 failures, 0 errors, 0 skipped** — warm and cold |  
| Groovy test compilation active | ✅ `Compiled 1 file.` present |  
| Surefire `**/*Spec.java` include + gmavenplus `compileTests` | ✅ **both present** |  
| Bytecode target | ✅ `major version: 69` (= Java 25) |  
| Build from **empty** local Maven repository | ✅ **SUCCESS** — 0 jars before → **201** after |  
| Cold vs. warm resolution | ✅ **identical** — 92 deps, md5 `6223a195e42060665972fc05985e9a93` (matches iterations 75–81) |  
| Effective Spring Framework | ✅ **7.0.11** across **all 9** artifacts — ⚠️ via `dependency:list`; **toolkit assertion never emitted** (§1) |  
| Effective Spring Boot parent | ✅ **4.0.10** (XML-parsed); latest 4.0 patch (4.0.11/4.0.12 → 404) |  
| `spring-boot-starter-web` → `-webmvc` recipe change preserved | ✅ present in pom, resolves at **4.0.10** |  
| `javax.*` / `jakarta.*` / `xmlns` in `src/` | ✅ **0 / 0 / 0** |  
| Java EE `javax.*` artifacts in resolved tree | ✅ **none** — jakarta-only |  
| Namespace at **bytecode** level | ✅ **0** `javax/servlet`, **84** `jakarta/servlet` |  
| §4.2 override signature vs. Spring's own jar | ✅ shipped method **is** `generateETagHeaderValue(InputStream, boolean)` |  
| Mixed javax/jakarta artifacts | ✅ **none** — Jackson 3.1.8 + exactly one by-design `com.fasterxml` artifact |  
| JUnit 4 / cglib / `org.codehaus.groovy` / `xml-apis` in tree | ✅ **none** |  
| Managed-entry audit, scoped to `<dependencyManagement>` | ✅ **1774** — the 4 pins **NOT MANAGED** (required); the rest **MANAGED** |  
| Declared deps / pinned / version-less (XML-parsed) | ✅ **19** / **4** / **15** |  
| `org.springframework:*` declarations | ✅ **9**, **0 duplicates**; `spring-context-support` + `spring-test` retained |  
| Local `<dependencyManagement>` / `<repositories>` | ✅ **both absent entirely** |  
| Stale pom markers (`spring.version>`, `repo.spring.io`, `RELEASE`, `cglib`, `codehaus.groovy`, `groovy-all`) | ✅ **0 hits each** |  
| §6.5 `junit-bom` / `junit-jupiter.version` pin (must NOT exist) | ✅ **none** |  
| §6.5 `spock.version` | ✅ **`2.5-groovy-5.0`** — `-groovy-6.0` correctly not adopted |  
| §6.4 `spring-boot-maven-plugin` / `repackage` (must be absent) | ✅ **absent** |  
| §6.7 `maven-compiler-plugin` (must be stable) | ✅ **3.16.0**, not 4.0.0-beta |  
| §6.3 `spring.threads.virtual.enabled` (must stay off) | ✅ **absent** |  
| §6.6 `mvnw` · `mvnw.cmd` · `.mvn/wrapper/*.properties` | ✅ **all 3 byte-identical by md5 to `73556be`** |  
| Recipe source changes preserved atop the recovery | ✅ `Integer.valueOf("1234")` present; **0** `@Autowired` |  
| Tests deleted / disabled / weakened | ✅ **none** — 4 test files byte-identical to `73556be`; inventory 5 → 5; **0** hits for 8 skip markers |  
| Fabricated / unresolvable coordinates | ✅ **none** — proven by the cold-repo build |  
| Logback configuration errors | ✅ **0** — formatted `TRACE`/`DEBUG` confirmed in the test run |  
| Artifact produced | ✅ `target/download-server-0.0.1-SNAPSHOT.jar` (**14 463 bytes**) |  
| Working tree vs. recovery commit `ee94389` | ✅ residual diff **empty — scoped AND unscoped** |  
| §6.2 CVE scanners / advisory DBs | ⛔ all 6 **absent**; OSV `000`, NVD `000`, Central `200` — CI-owner gap |  
| §6.8 `cmp` / `diff` / `strings` | ⛔ **all three absent** — md5 used throughout |  
| CI configuration present | ✅ **none exists** — `find` returns zero hits |  
| CodeKB availability | ⛔ **unavailable, 13th consecutive iteration** |  
  
ℹ️ **Changes are left uncommitted in the working tree** for the harness's commit / PR step, matching the pattern that produced PRs for iterations 70–81.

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

💳 Estimated Claude CLI usage (USD): 4.958317  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
