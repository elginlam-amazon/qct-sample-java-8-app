# 📊 Executive Report — Java 25 Version Upgrade (Iteration 73)  
  
**Module:** `com.nurkiewicz.download:download-server` · **Starting commit:** `73556be`  
**Baseline the recipes actually saw:** Spring Boot **1.2.3.RELEASE** · `source/target` **1.8**  
**Target reached:** JDK **25** · Spring Boot **4.0.10** · Spring Framework **7.0.11** · Jakarta EE 11  
**Outcome:** `mvn -B clean install` → ✅ **BUILD SUCCESS** · **0 compilation errors** · **0 Maven warnings** · **12/12 tests passing**  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **The upgrade is complete and verified.** The module compiles and tests green on JDK 25 (Corretto 25.0.5.1, aarch64) against Spring Boot 4.0.10 / Spring Framework 7.0.11. **Four consecutive `clean install` runs this iteration, all `BUILD SUCCESS`** — one of them from a **genuinely empty local Maven repository**, so no coordinate is inherited from a warm cache.  
- 🤖 **OpenRewrite ran two recipe phases, both `BUILD SUCCESS`, and between them changed exactly 3 files** — `pom.xml` (twice), `MainApplication.java`, `DownloadController.java` (log lines 55, 85, 169, 225). Self-reported saving **1h + 2h 32m = 3h 32m**.  
- 🚨 **This iteration began from a regression, not from iteration 72's end state.** `HEAD` was `73556be` ("reset pom.xml to original version") for the **fourth consecutive iteration**. The `DependenciesInUse` table proves what the recipes saw: its **single data row** is `org.mockito:mockito-core:1.10.19` — the mockito that Boot **1.2.3**'s `spring-boot-starter-test` pulls (Boot 4.0.10 pulls 5.20.0). The recipes re-ran against the original pom.  
- 🧑‍💻 **The recipes left a build that could neither resolve nor compile.** They produced a Boot 4.0.10 parent still paired with Groovy 2.4, Spock 1.0, cglib 3.1, Guava 29 and a plain-`http://` milestone repo. The Claude CLI backstop closed that gap.  
- ⚡ **Recovery replaced re-derivation.** Iteration 72's commit `4095916` was still reachable via `git reflog`, so its reconciled `pom.xml` and five source fixes were restored verbatim and independently re-verified. **Cost of the reset fell from a full iteration to ~2 minutes.**  
- 🧪 **The highest-value outcome is verification, not the error count.** A suite that had **never executed** under the baseline `surefire:2.17` now runs **12 passing specs** — the only reason this migration can be called *verified* rather than merely *compiling*.  
  
### 1a. ⚠️ Accuracy note — the Spring outcome, stated precisely  
  
- 🚨 **The toolkit's own Spring assertion was never emitted.** Searching the **toolkit-only region of the log (lines 1–254, before the Claude CLI handoff at line 255)** returns **no match** for `Verified: effective Spring Framework version …` and **no match** for `WARNING: … still < 5.3`. Later hits in the file are this report's own text echoed into the transcript. **No toolkit-verified Spring figure exists for this run — in either direction.**  
- ✅ **The effective Spring outcome, from applied-change lines + data tables + the resolved build: Spring Framework 7.0.11 — target reached and far exceeded.** This is **not** an incomplete Spring upgrade; the 5.3 threshold is not remotely in question.  
  
| Evidence source | What it shows |  
| --- | --- |  
| Log line 223 (applied) | `UpgradeParentVersion: {groupId=org.springframework.boot, artifactId=spring-boot-starter-parent, newVersion=4.0.x}` |  
| Log line 224 (applied) | `ChangeDependency: {oldArtifactId=spring-boot-starter-web, newArtifactId=spring-boot-starter-webmvc, newVersion=4.0.x}` |  
| Log lines 187–210 (applied tree) | `UpgradeSpringFramework_5_0 → 5_1 → 5_2 → 5_3 → 6_0` |  
| Log lines 211–214 (applied tree) | `JakartaEE10 → JavaxMigrationToJakarta → JavaxServletToJakartaServlet → AddDependency` |  
| `SourcesFileResults` (phase 2) | Non-zero-saving rows for `UpgradeSpringFramework_5_0/5_1/5_2/5_3` and `UpgradeSpringBoot_2_0 … 4_0` |  
| `mvn dependency:list` (this run, cold + warm) | `spring-core/web/webmvc/context/beans/aop/expression/test` **all 7.0.11**; parent **4.0.10** |  
  
- 📌 Treat 7.0.11 as **`dependency:list` evidence gathered here, not a toolkit assertion.** `progress.json` still reads `post_verification: "not_started"` and no `runtime-validation.log` exists for iteration 73.  
- ⚠️ `initial_build: "success"` in `progress.json` is **misleading**: that build ran the **pre-reset, Boot-1.2.3 / Java-1.8** tree and executed **no tests**.  
- ℹ️ **Toolkit NOTE captured verbatim (line 254):** *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected … must be validated/upgraded separately (Claude build-fix leg)."* Those are the 9 bare `org.springframework:*` declarations — now **all BOM-managed at 7.0.11 with no explicit versions**, so the gap the NOTE warns about is closed.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Phase A — 🤖 OpenRewrite, what was *actually applied*  
  
Reported from the `Changes have been made to …` lines and the data tables — **not** from `Starting …` intent lines.  
  
| Phase | Recipe | Files actually changed | Non-zero-saving rows | Self-reported saving | Wall clock |  
| --- | --- | --- | --- | --- | --- |  
| 1 | `com.amazonaws.java.migrate.UpgradeToJava25` | `pom.xml`, `MainApplication.java` | **12** | **1h** | 33.9 s |  
| 2 | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` | `pom.xml`, `DownloadController.java` | **30** | **2h 32m** | 1 m 14 s |  
  
- 📊 **Phase 1 leaf changes (Java 25)** — `UseMavenCompilerPluginReleaseConfiguration` · `UpdateMavenProjectPropertyJavaVersion` (`java.version` → 25) · `UpgradePluginVersion` (compiler → 3.16.0) · `UpgradeDependencyVersion` · `AddMockitoJavaAgentToMavenSurefirePlugin` (the surefire `-javaagent` byte-buddy line) · `PrimitiveWrapperClassConstructorToValueOf`  
- 📊 **Phase 2 leaf changes (Boot 4.0)** — `UpgradeParentVersion` (→ 4.0.x) · `ChangeDependency` (`starter-web` → `starter-webmvc`) · `AddDependency` (`jakarta.servlet-api`) · `ExcludeDependency` + `RemoveExclusion` (JUnit 4→5) · `RemoveDependency` · `RemoveDuplicateDependencies` · `UpgradeApacheHttpClient_5` · `NoAutowiredOnConstructor`  
- ⚠️ **Row counts are mostly bookkeeping:** `SourcesFileResults` holds **281 rows / 15 source paths** (phase 1) and **507 rows / 14 source paths** (phase 2), but only **12 + 30 = 42** rows carry a non-zero `estimatedTimeSaving`. The rest covers files that were *parsed*, not modified — `git diff` confirms only the 3 files above changed.  
- 🧭 **The namespace migration was performed by the recipe, toward jakarta** (lines 211–214). Spring 7 / Tomcat 11 are **jakarta-only** — there is no javax variant to remain on.  
- 🧹 `RemoveDuplicateDependencies` fixed a **genuine pre-existing pom defect**: line 115 warned `'dependencies.dependency…' must be unique: org.springframework:spring-test:jar -> duplicate declaration of version 4.1.6.RELEASE @ line 164`. ✅ Confirmed resolved — the final pom emits no malformed-model warning.  
- 🌐 **Repository access failures logged in both phases:** `http://repo.spring.io/milestone/` (plain HTTP, blocked by Maven 3.9), plus `repository.apache.org`, `oss.sonatype.org` and `central.sonatype.com` snapshot repos. The milestone repo was removed in the backstop; Boot 4.0.10 is GA on Central.  
- 🪵 Phase-2 compile logged the build's only code warning (line 139): `FileSystemPointer.java uses or overrides a deprecated API`.  
  
### Phase B — 🧑‍💻 Claude CLI backstop  
  
The recipes produced a Boot 4.0.10 parent still paired with a JDK-8-era dependency set. Everything below was **untouched by any recipe**:  
  
| Area | Why it was necessary |  
| --- | --- |  
| Recovery of iteration 72's `pom.xml` + `src/` from `git reflog` | The reset had discarded all prior dependency reconciliation |  
| Spring 7 `ShallowEtagHeaderFilter` extension point | The only hard compilation error |  
| 7 dependency / repository reconciliations | Several were fatal on JDK 25 (§4.2) |  
| Groovy compilation + Surefire discovery | Test suite had **never been executed** |  
| `logback.xml` root appender | Service emitted **no logs at all** |  
| `Files.hash` deprecation | The build's last remaining warning |  
  
**No new code was authored this iteration** — the recovered state compiled clean on first attempt. The work was recovery plus independent re-verification.  
  
---  
  
## 3. 🧰 Tools Used  
  
- ☕ **Java SDK — Amazon Corretto 25.0.5.1** (`OpenJDK 25.0.5.1+2-LTS`, aarch64). All compilation at `release 25` (log lines 138, 148); Groovy test bytecode also targeted to 25.  
- 🔨 **Apache Maven 3.9.16** · `maven-compiler-plugin` **3.16.0** · `surefire` **3.5.6** · `gmavenplus-plugin` **5.1.0** · `maven-dependency-plugin` (`properties` goal, for the byte-buddy agent path).  
- 🤖 **OpenRewrite `rewrite-maven-plugin` 6.42.0** — two AWS-curated recipe trees:  
  - `com.amazonaws.java.migrate.UpgradeToJava25` (wraps `UpgradeToJava17` → `Java8toJava11`, `UpgradeBuildToJava21/25`, `UpgradePluginsForJava25`)  
  - `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` (wraps the full `2.0 → 2.7 → 3.0 → 3.5 → 4.0` ladder, incl. `UpgradeSpringFramework_5_0…6_0`, `JakartaEE10`, `SpringBoot2JUnit4to5Migration`)  
  - 📊 Data tables emitted: `SourcesFileResults`, `RecipeRunStats`, `DependenciesInUse`, `ExplainDependenciesInUse`  
  - ⚠️ Both phases logged JDK-25 `sun.misc.Unsafe::objectFieldOffset` deprecation warnings from the plugin's own **Caffeine 2.9.3** — plugin-internal, not from application code.  
- 🧠 **Claude CLI 2.1.335 (Claude Code)** — model **`global.anthropic.claude-opus-5` (Claude Opus 5)**, per the log's `[system] init (model=global.anthropic.claude-opus-5)` (line 258). Ran the automated build-fix leg and this report.  
- 🔍 **`git reflog` / `git show` / `git diff`** — the decisive tools this iteration; recovered commit `4095916` and proved the recovery lossless **before** applying it.  
- 🔍 **`unzip` + `grep -a` against the resolved `spring-web-7.0.11.jar`** — read the real `ShallowEtagHeaderFilter` signature and servlet namespace from the jar rather than from recall.  
- 🌐 **`curl` against `repo.maven.apache.org/…/maven-metadata.xml`** — every declared coordinate re-confirmed to exist on Central **this run**.  
- ❌ **CodeKB unavailable** — no `mcp__codekb__*` tools were exposed (fourth consecutive iteration). Old-code mapping used direct reads (8 main + 4 test sources; adequate at this size, would not scale).  
  
---  
  
## 4. 💻 Code Changes  
  
### 4.1 🔴 The one compilation error — Spring 7 extension point  
  
```  
src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java:[8,9]  
  method does not override or implement a method from a supertype  
```  
  
Spring replaced the buffered byte-array hook with a streaming one — confirmed from the resolved jar, not from memory.  
  
```diff  
- protected String generateETagHeaderValue(byte[] bytes) {  
-     final HashCode hash = Hashing.sha512().hashBytes(bytes);  
-     return "\"" + hash + "\"";  
+ protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException {  
+     final HashCode hash = Hashing.sha512().hashBytes(inputStream.readAllBytes());  
+     return (isWeak ? "W/\"" : "\"") + hash + "\"";  
  }  
```  
  
- ✅ SHA-512 digest and strong-ETag quoting preserved **byte-for-byte** on the default path.  
- ➕ The `isWeak` branch is **behaviour the old signature could not express**; a strong ETag for a weak request violates the HTTP spec. `W/` matches Spring's own implementation. Consuming the stream is safe — the caller writes the body from its own cached buffer.  
  
### 4.2 📦 Dependency reconciliation (recipes touched none of these)  
  
| Coordinate | Before | After | Why |  
| --- | --- | --- | --- |  
| `repo.spring.io/milestone` | `http://` | **removed** | Logged unreachable in **both** phases (lines 53, 165); Maven 3.9 routes plain HTTP to `maven-default-http-blocker`. Boot 4.0.10 is GA on Central |  
| `org.codehaus.groovy:groovy-all` | 2.4.16 + pin | **`org.apache.groovy:groovy`, test scope, BOM-managed 5.0.8** | Groovy 2.4 cannot read class-file v69; groupId moved at Groovy 4. Pin **deleted**, not re-pinned. Scope narrowed — no main source is Groovy |  
| `spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** | Spock 1.x is a JUnit 4 runner, Groovy-2.4-only. Its now-dead `groovy-all` / `junit` exclusions were dropped |  
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Spock 1.x's mocking backend only; Spock 2 uses byte-buddy 1.17.8. cglib 3.1's bundled ASM cannot parse JDK 25 bytecode — and it was shipping in the jar. Verified unreferenced across `src/` |  
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | Predates JDK 25. `-jre` classifier retained deliberately — a bare `33.8.0` does not exist on Central |  
| `commons-io` | 2.4 | **2.22.0** | Newest on Central; not BOM-managed. `FileUtils.ONE_MB` unchanged |  
| `spring.version` property | `4.1.1.RELEASE` | **removed** | Dead since the Boot parent arrived — referenced by nothing, a stale trap for the next reader |  
  
- ✅ **No explicit version remains on any BOM-managed coordinate.** The only pins left are `guava`, `commons-io` and `spock.version` — none of which Boot 4.0.10 manages.  
- ✅ **Jakarta-only, verified on the resolved tree:** `jakarta.servlet-api` 6.1.0 · `jakarta.annotation-api` 3.0.0 · `jakarta.activation-api` 2.1.4 · `jakarta.xml.bind-api` 4.0.5 · Tomcat **11.0.27**. **Zero Java EE `javax.*`** in `src/`; **no JUnit 4, no cglib, no `org.codehaus.groovy`** anywhere in the tree.  
- 🔬 **Jackson, stated precisely:** `tools.jackson.core:jackson-core`/`jackson-databind` are **3.1.8**, while `com.fasterxml.jackson.core:jackson-annotations` is **2.21**. Jackson 3 still consumes annotations from the `com.fasterxml` groupId, so that 2.x coordinate is **correct by design, not stale or mixed**. Both are BOM-managed and undeclared. 🎯 A CVE scan will flag the `com.fasterxml` groupId — it must **not** be "fixed" by forcing a 3.x version that does not exist.  
  
### 4.3 🧪 The dead test suite — revived  
  
- ➕ `gmavenplus-plugin` 5.1.0 (`compileTests`, `targetBytecode=25`) — **nothing otherwise compiled `src/test/groovy`**.  
- ➕ Surefire `<includes>` widened with `**/*Spec.java` — the file is `DownloadControllerTest.groovy` but the class inside is `DownloadControllerSpec`, a **pre-existing filename/classname mismatch**. Surefire matches the *class* name, so the default `*Test` include never found it.  
- 📈 Result: **0 tests → 12 passing.**  
- ⚠️ **This is the build's most fragile point:** remove that include or the gmavenplus execution and the suite silently stops running **while the build stays green**.  
  
### 4.4 🧊 Cold-resolution proof — built from an empty local repository  
  
```  
mvn -B -Dmaven.repo.local=/tmp/m2-clean-itr73 clean install   → BUILD SUCCESS  
```  
  
- 🧊 **The repository was genuinely cold:** the directory did not exist before the command and ended at **104 MB / 201 jars**, every one fetched fresh from Central.  
- ⚠️ **Do not read `grep -c "Downloaded from"` as a download count** — it returns **0** here because `-B` batch mode suppresses transfer logging in Maven 3.9.16. The populated directory, not the log, is the evidence.  
- ✅ **Resolution is byte-identical cold vs. warm** — same 92 dependencies, same MD5 (`646286386aa434dff6055e0147734b3d`). No version is cache-dependent, and no coordinate is fabricated.  
  
### 4.5 📝 `logback.xml` · 🧹 `FileSystemPointer`  
  
- An inline `<appender>` nested inside `<root>` attaches nothing — the service emitted **no logs at all**. Named the console appender and referenced it via `<appender-ref>`. Logback config errors: 1 ERROR + 1 WARN → **0**.  
- `Files.hash(target, Hashing.sha512())` → `Files.asByteSource(target).hash(Hashing.sha512())`. Same digest; clears the deprecation logged at line 139.  
  
### 4.6 ✅ Test integrity  
  
- **No test deleted, disabled, skipped, excluded or weakened; no assertion relaxed.** `DownloadControllerTest.groovy` is **byte-for-byte unchanged (0 diff lines)** — all 12 specs assert exactly what they asserted before.  
- The only test-source edit is the `Sha512ShallowEtagHeaderFilter` **fixture** (§4.1) — required by the Spring 7 signature; it asserts nothing.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### 5.1 What the tooling reported  
  
| Source | Figure |  
| --- | --- |  
| OpenRewrite phase 1 (`Estimate time saved:`) | **1h** |  
| OpenRewrite phase 2 (`Estimate time saved:`) | **2h 32m** |  
| **OpenRewrite self-reported total** | **3h 32m** |  
| Sum of the 42 non-zero `estimatedTimeSaving` rows in `SourcesFileResults` | **3h 27m** (3600 s + 8820 s) |  
  
- ✅ **The two figures agree to within ~2%** (3h 27m vs 3h 32m), so the headline number is **corroborated by the per-row data** for this run.  
- 📌 **Correction to iteration 72's report**, which claimed these disagree by ~2.5× (data table "~1h 07m"). Against iteration 73's tables that is **wrong** — it appears to have counted only *deduplicated* leaf recipes (31 distinct path+recipe pairs, and 14 if narrowed further) instead of all 42 non-zero rows. **Use the row sum; do not repeat the 2.5× discrepancy claim.**  
  
### 5.2 Assessment against actual scope  
  
- 🤖 **Genuinely automated, genuinely time-saving (~1.5–2h):** walking the Boot `1.2.3 → 4.0` parent ladder across 11 minors, the `starter-web → starter-webmvc` rename, the `java.version`/compiler-`release` switch, `@Autowired` removal, `new Integer(…)` → `valueOf`, and the JUnit 4→5 exclusion dance. Hand-deriving that version ladder is exactly the error-prone lookup work recipes do well.  
- 🧑‍💻 **NOT saved by automation (~3–4h of expert work):** all 7 dependency reconciliations, the Spring 7 ETag signature change, the Groovy 2.4 → 5.0 / Spock 1 → 2 toolchain revival, the cglib removal, and the logback fix. The recipes left a tree that **could not resolve or compile**; every one of these needed judgment and jar inspection.  
- 📉 **Net realistic saving for a full manual upgrade of this module: ~2–3 hours**, against a total effort of roughly 5–7 hours. Automation covered the mechanical ~35–40%, not the majority.  
- ⚠️ **Iteration-73-specific saving: ~2–3 hours, but it is an artifact of a bug, not of the tooling.** Recovering `4095916` from the reflog avoided re-deriving the 7 decisions in §4.2 from scratch. **That saving must NOT be credited as a tooling benefit — it is the cost of the reset defect being partially refunded.** Fixing the reset removes both the cost and the "saving"; counting it would overstate the toolkit by roughly 2× on this module.  
  
---  
  
## 6. 📝 Next Steps  
  
All items are **non-blocking**; none prevented this iteration from completing.  
  
### 6.1 🚨 Process risks — escalate first  
  
- 🚨 **The `pom.xml` reset has now recurred four iterations running (70, 71, 72, 73).** `HEAD` is `73556be` every time, so the recipes always re-run against the Boot-1.2.3 original — proven here by the lone `DependenciesInUse` row, `mockito-core:1.10.19`. **Treat this as a confirmed harness-loop defect and fix it at the loop, not in the module.**  
- 🎯 **Keep the recovery playbook as the first action of the next iteration** — it has now worked twice:  
  1. `git reflog | grep "Upgrade to Java 25"` → newest sha (this iteration: `4095916`).  
  2. `git diff` the working tree against it **first** — confirm the commit supersedes the recipe output rather than conflicting with it.  
  3. `git checkout <sha> -- pom.xml src/`, then `mvn -B clean install`.  
  - §4.2 remains the authoritative fallback record of the 7 dependency decisions if no commit is reachable.  
- 🚨 **The injected carry-over is length-truncated and silently drops hard constraints.** The copy delivered this iteration ended mid-sentence in §6.3, omitting §6.4–§6.7 — which contain three *"do not do this"* warnings. 🎯 **Read `/data/iteration-<N-1>/summary.md` from disk; never rely on the injected text.**  
- 🚨 **A boilerplate follow-up prompt instructed "Stay on the `javax.*` namespace". It was NOT applied, and must never be.** Following it literally would undo the entire upgrade:  
  
| Check | Finding |  
| --- | --- |  
| `javax.*` / `jakarta.*` imports in `src/` | **zero of each** — every import is `java.*`, `org.springframework.*`, `com.google.*`, `org.slf4j.*`, `commons-io`, `spock` |  
| `ShallowEtagHeaderFilter.class` in resolved `spring-web-7.0.11.jar` | references `jakarta/servlet/{FilterChain,ServletException,ServletRequest,ServletResponse,http/HttpServletRequest}` · **zero `javax/servlet` references** |  
  
  - 🧭 The instruction is **vacuous at source level and impossible at dependency level**: no source names either namespace, and Spring 7 / Tomcat 11 are jakarta-only. Reverting would mean downgrading Spring **7.0.11 → ≤5.3** and Boot **4.0.10 → ≤2.7**.  
  - ✅ Matches the standing guardrail: migrate to jakarta **only** on a jakarta line (which this is), and **never downgrade a dependency to a javax-based version** to get past a build issue.  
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
- ⚠️ **3 of the 4 injected dependency learnings still do not apply — re-confirmed against this run's cold resolved tree:** "bump Boot to 3.5.x for Spring 6.2" is **surpassed** (Boot 4.0.10 / Spring 7.0.11); `logback`/`assertj`/`xmlunit2`/`json-smart` overrides are **redundant** — all four predicted values confirmed exactly (**1.5.38 / 3.27.7 / 2.10.4 / 2.6.1**, BOM-managed, undeclared); a `jackson-bom.version` override would have **no effect** (see the §4.2 Jackson note for the precise lineage split). ✅ The 4th **is** applied — it is why Guava is pinned `33.8.0-jre`.  
- 🔁 **Re-run the toolkit's post-verification step.** Harness-owned; `progress.json` reads `post_verification: "not_started"`, no `runtime-validation.log` exists for iteration 73, and **no toolkit Spring assertion has ever been emitted for this run** (§1a).  
  
### 6.3 🔭 Validation recommended before release  
  
- ✅ **Cold-repository rebuild: DONE this iteration, no longer outstanding** (§4.4). CI should still own it as a standing regression gate, but it is **not** an open gap.  
- 🧵 **Add a CI assertion that the build reports `Tests run: 12`.** Guards the fragile Groovy/Surefire wiring (§4.3), which can regress silently while the build stays green.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither route depends on it, but no test can prove what external callers send.  
- 📅 **`@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>`** binds via `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. **Positively confirmed working** — the 3 `If-Modified-Since` specs pass on Spring 7 / JDK 25. Still one deprecation-for-removal from breaking; `Optional<Instant>` / `Optional<ZonedDateTime>` would remove the exposure. Left alone as a behaviour change outside upgrade scope.  
- 🧵 **`spring.threads.virtual.enabled=true` deliberately NOT enabled** for this blocking, download-heavy workload: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first.  
  
### 6.4 📦 Fat-jar packaging — ordering constraint  
  
- ℹ️ `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar. This matches the original build exactly and was left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect, not fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with fat-jar packaging, never after.**  
  
### 6.5 📌 Pin to watch — Spock vs. JUnit Platform major  
  
- ⚠️ Spock `2.5-groovy-5.0` is published against `junit-bom:5.14.4` (Platform 1.14) but runs here on Boot-managed **JUnit 6.0.3** — a platform major it was not compiled against. All 12 specs pass, but neither project certifies the pairing.  
- ✅ **Re-checked Central this iteration:** `<release>` for `spock-core` is **`2.5-groovy-6.0`**. Still **no Spock release declares JUnit Platform 6 support**, and `2.5-groovy-5.0` remains correct because the Boot BOM manages Groovy **5.0.8**; the `groovy-6.0` variant would need a Groovy 6 line the BOM does not manage.  
- 🚫 Do **not** react by pinning `junit-jupiter.version` back to 5.x — that drags `spring-test` 7.0.11 off its own tested platform. Prefer a newer Spock when one ships with Platform 6 support.  
  
### 6.6 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — architecture, not migration. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Now correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.web.filter` package purely to reach a `protected` method. Promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Pruning the redundant `org.springframework:*` declarations — 7 of the 9 are removable**, since `spring-boot-starter-webmvc` transitively supplies `spring-core`, `spring-context`, `spring-web`, `spring-beans`, `spring-webmvc`, `spring-aop`, `spring-expression`. ⚠️ **`spring-context-support` is NOT in that set and must stay**; **`spring-test` must also stay** (it is excluded from `spring-boot-starter-test`). Purely cosmetic — **an iteration that prunes all 9 will break the build.**  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`**, so the `**/*Spec.java` Surefire include reads as obvious rather than arbitrary (§4.3).  
- 🧹 **`commons-codec` is declared but unused** — no hits for `codec` / `DigestUtils` / `Base64` in `src/`; all hashing goes through Guava. Removal candidate, but BOM-managed at 1.19.0 so not stale.  
- 🧹 **Delete the unused `Integer temp`** local in `MainApplication.main` — dead in the original, correctly de-deprecated by the recipe, still pointless.  
- 🤖 **Re-index CodeKB for this module** — no `mcp__codekb__*` tools were available for the fourth consecutive iteration.  
  
### 6.7 ⬆️ Spring Boot line  
  
- 📍 On **4.0.10**. **Re-verified against Central this iteration:** `spring-boot-starter-parent:4.0.11` returns **404**, so this is the latest patch of the selected track, mapping to Spring Framework 7.0.  
- 📈 Later lines exist (Central `<release>` is now **4.2.0**). Moving up was **deliberately not done**: the 4.0 line builds, is internally consistent, and standing guidance is to avoid gratuitous bumps. Revisit if 4.0 leaves support or if §6.2's CVE scan forces it.  
- ℹ️ `maven-compiler-plugin`'s Central `<release>` is now `4.0.0-beta-5`. **Deliberately not adopted** — 3.16.0 is the newest stable; a beta plugin has no place in a production build.  
  
---  
  
## ✅ Verification Results  
  
| Check | Result |  
| --- | --- |  
| `mvn -B clean install` (Corretto 25.0.5.1) | ✅ **BUILD SUCCESS** (4 consecutive runs this iteration) |  
| Build from **empty local Maven repository** | ✅ **BUILD SUCCESS** — 201 jars / 104 MB resolved fresh |  
| Cold vs. warm dependency resolution | ✅ **byte-identical** — 92 deps, MD5 `646286386aa434dff6055e0147734b3d` |  
| Compilation errors | ✅ **0** |  
| Maven `WARNING` / `ERROR` lines | ✅ **0** / **0** |  
| Malformed-model warning (duplicate `spring-test`) | ✅ **0** (was 1 per recipe scan, log line 115) |  
| Main / test sources compiled | ✅ 8 Java · 3 Java + 1 Groovy (Groovy 5.0.8, bytecode 25) |  
| Tests | ✅ **12 run, 0 failures, 0 errors, 0 skipped** (was 0 executed at baseline) |  
| Tests deleted / disabled / weakened | ✅ **none** — `DownloadControllerTest.groovy` byte-for-byte unchanged |  
| Effective Spring Framework | ✅ **7.0.11** — target reached and exceeded (`dependency:list` evidence; **toolkit assertion absent**, §1a) |  
| Effective Spring Boot | ✅ **4.0.10** — latest patch of the 4.0 line (4.0.11 → 404) |  
| `javax.*` EE references in `src/` | ✅ **none** |  
| Mixed javax/jakarta artifacts | ✅ **none** (Jackson annotations 2.21 is by-design, §4.2) |  
| JUnit 4 / cglib / `org.codehaus.groovy` in tree | ✅ **none** |  
| Explicit versions on BOM-managed coordinates | ✅ **none** (only guava, commons-io, spock pinned) |  
| Stale pom markers (`spring.version`, `repo.spring.io`, `RELEASE`) | ✅ **none** |  
| Fabricated / unresolvable coordinates | ✅ **none** — all declared `.pom` files return HTTP 200 on Central |  
| Logback configuration errors | ✅ **0** (was 1 ERROR + 1 WARN) |  
| Artifact produced | ✅ `target/download-server-0.0.1-SNAPSHOT.jar` |  
  
ℹ️ **Changes are left uncommitted in the working tree** for the harness's commit / PR step (`pullrequest_submission: "not_started"`), matching the pattern that produced PRs for iterations 70–72.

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

💳 Estimated Claude CLI usage (USD): 5.082483  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
