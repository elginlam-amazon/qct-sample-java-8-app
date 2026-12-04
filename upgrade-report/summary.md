# 📊 Executive Report — Java 25 Version Upgrade (Iteration 71)  
  
**Module:** `com.nurkiewicz.download:download-server` · **Starting commit:** `73556be`  
**Target:** JDK 25 · Spring Boot 4.0.10 · Spring Framework 7.0.11 · Jakarta EE 11  
**Outcome:** ✅ `mvn -B clean install` → **BUILD SUCCESS** · **0 compilation errors** · **0 deprecation warnings** · **12/12 tests passing**  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **The upgrade is complete and verified.** The module builds and tests green on JDK 25 (Corretto 25.0.5.1) against Spring Boot 4.0.10 / Spring Framework 7.0.11, resolved from a genuinely **empty `~/.m2`** — every coordinate was downloaded and resolved fresh this run, so nothing is inherited from a warm cache.  
- 🔁 **This iteration began from a regression, not from iteration 70's end state.** Commit `73556be` ("reset pom.xml to original version") had reverted `pom.xml` to the Boot-1.2.3-era original. The prior iteration's source changes survived; its entire dependency reconciliation did not. All of it had to be re-derived.  
- 🤖 **OpenRewrite ran two recipe phases, both `BUILD SUCCESS`, and together changed 3 files** — `pom.xml` (twice) plus one source file per phase. **14 distinct leaf changes** total, self-reported at **3h 32m** saved.  
- 🧑‍💻 **The recipes left a build that could not compile or even resolve.** The Claude CLI backstop fixed one hard compilation error, reconciled 7 dependency/repository decisions the recipes never touched, and revived a test suite that had **never executed**.  
- 🧪 **The highest-value outcome is verification, not the error count.** A suite that had never run became **12 passing specs** — the only reason this migration can be called *verified* rather than merely *compiling*.  
  
### 1a. ⚠️ Accuracy note — the Spring outcome, and what the log does *not* contain  
  
- 🚨 **The toolkit's own Spring assertion was never emitted.** Neither `Verified: effective Spring Framework version …` nor `WARNING: … still < 5.3` appears **anywhere** in `code-upgrade.log`, `job.log`, or `claude-cli-output.log`. The only matches in those files are the grep commands this report's author ran, echoed into the transcript. **No toolkit-verified Spring figure exists for this run.**  
- ✅ **The effective Spring outcome, determined instead from the OpenRewrite data tables plus the resolved build:** **Spring Framework 7.0.11 — target reached and far exceeded** (the 5.3 threshold is not remotely in question).  
  
| Evidence source | What it shows |  
| --- | --- |  
| Log, applied-change line | `UpgradeParentVersion: {groupId=org.springframework.boot, artifactId=spring-boot-starter-parent, newVersion=4.0.x}` |  
| Log, applied-change line | `ChangeDependency: {oldArtifactId=spring-boot-starter-web, newArtifactId=spring-boot-starter-webmvc, newVersion=4.0.x}` |  
| `SourcesFileResults.csv` | `UpgradeParentVersion`, `ChangeDependency`, `AddDependency`, `ExcludeDependency`, `RemoveExclusion`, `RemoveDuplicateDependencies` — all applied to `pom.xml` |  
| `mvn dependency:list` (final) | `spring-core` / `spring-web` / `spring-webmvc` / `spring-context` **all `7.0.11`**, parent `4.0.10` |  
  
- 📌 Treat the 7.0.11 figure as **`dependency:list` evidence gathered here, not as a toolkit assertion.** The toolkit's post-verification step has still not run (`progress.json` → `post_verification: "not_started"`), so no `runtime-validation.log` exists for iteration 71.  
- ⚠️ `initial_build: "success"` in `progress.json` is also misleading: that build ran the **pre-reset** tree. Against the tree as handed to this iteration, `mvn clean test-compile` failed immediately — first on parent resolution, then on `Sha512ShallowEtagHeaderFilter`.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Phase A — 🤖 OpenRewrite, what was *actually applied*  
  
Reported from the `Changes have been made to …` lines and the data tables — **not** from `Starting …` intent lines.  
  
| Phase | Recipe | Files actually changed | Distinct leaf changes | Self-reported saving |  
| --- | --- | --- | --- | --- |  
| 1 | `com.amazonaws.java.migrate.UpgradeToJava25` | `pom.xml`, `MainApplication.java` | **6** | **1h** |  
| 2 | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` | `pom.xml`, `DownloadController.java` | **8** | **2h 32m** |  
  
- ⚠️ `SourcesFileResults.csv` lists 279 / 505 rows across 13 and 12 source paths, but **only 4 of those rows carry a non-zero `estimatedTimeSaving`**. The rest are recipe-tree bookkeeping for files that were parsed, not modified — `git diff` confirms only the files above changed.  
  
**Phase 1 leaf changes (Java 25):** `UseMavenCompilerPluginReleaseConfiguration` · `UpdateMavenProjectPropertyJavaVersion` (`java.version` → 25) · `UpgradePluginVersion` (compiler 3.16.0) · `UpgradeDependencyVersion` · `AddMockitoJavaAgentToMavenSurefirePlugin` (the surefire `-javaagent` byte-buddy line) · `PrimitiveWrapperClassConstructorToValueOf`  
  
**Phase 2 leaf changes (Boot 4.0):** `UpgradeParentVersion` (→ 4.0.x) · `ChangeDependency` (`starter-web` → `starter-webmvc`) · `AddDependency` (`jakarta.servlet-api`, via `JavaxServletToJakartaServlet`) · `ExcludeDependency` + `RemoveExclusion` (JUnit 4→5) · `UpgradeDependencyVersion` · `RemoveDuplicateDependencies` · `NoAutowiredOnConstructor`  
  
- 🧭 **The namespace migration was performed by the recipe, toward jakarta.** `UpgradeSpringFramework_6_0 → JakartaEE10 → JavaxMigrationToJakarta → JavaxServletToJakartaServlet → AddDependency` is in the applied tree. Spring 7 / Tomcat 11 are jakarta-only; there is no javax variant to remain on.  
- 🧹 `RemoveDuplicateDependencies` fixed a genuine pre-existing pom defect — both recipe scans warned `'dependencies.dependency…' must be unique: org.springframework:spring-test:jar -> duplicate declaration of version 4.1.6.RELEASE`. **Confirmed resolved:** `mvn validate` on the final pom emits no malformed-model warning.  
  
### Phase B — 🧑‍💻 Claude CLI backstop  
  
| Area | Why it was necessary |  
| --- | --- |  
| Spring 7 `ShallowEtagHeaderFilter` extension point | **The only compilation error** (§4.1) |  
| 7 dependency / repository reconciliations | Recipes touched none of them; several were fatal on JDK 25 (§4.2) |  
| Groovy compilation + Surefire discovery | Test suite had **never been executed** (§4.3) |  
| `logback.xml` root appender | Service emitted **no logs at all** (§4.4) |  
| `Files.hash` deprecation | The build's only remaining warning (§4.5) |  
  
---  
  
## 3. 🧰 Tools Used  
  
- ☕ **Java SDK — Amazon Corretto 25.0.5.1** (`OpenJDK 25.0.5.1+2-LTS`, aarch64). All compilation at `release 25`; Groovy test bytecode also targeted to 25.  
- 🔨 **Apache Maven 3.9.16**, `maven-compiler-plugin` 3.16.0, `surefire` 3.5.6, `gmavenplus-plugin` 5.1.0.  
- 🤖 **OpenRewrite `rewrite-maven-plugin` 6.42.0** — two AWS-curated recipe trees:  
  - `com.amazonaws.java.migrate.UpgradeToJava25` (wraps `UpgradeToJava17` → `Java8toJava11` → `UpgradeBuildToJava21/25`, `UpgradePluginsForJava25`)  
  - `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` (wraps the full `2.0 → 2.7 → 3.0 → 3.5 → 4.0` ladder, incl. `UpgradeSpringFramework_5_0…6_0`, `JakartaEE10`, `SpringBoot2JUnit4to5Migration`)  
  - 📊 Data tables emitted: `SourcesFileResults`, `RecipeRunStats`, `DependenciesInUse`, `ExplainDependenciesInUse`  
- 🧠 **Claude CLI 2.1.335 (Claude Code)** — model **`global.anthropic.claude-opus-5` (Claude Opus 5)**, per the log's `[system] init (model=global.anthropic.claude-opus-5)`. Ran the automated build-fix leg and this report.  
- 🔍 **`javap -protected`** against the *resolved* `spring-web-7.0.11.jar` — used to read the real `ShallowEtagHeaderFilter` signature rather than recall it.  
- 🌐 **`curl` against `repo.maven.apache.org/…/maven-metadata.xml`** — every version written into `pom.xml` was confirmed to exist on Central **before** being written.  
- ❌ **CodeKB unavailable** — no `mcp__codekb__*` tools were exposed. Old-code mapping used direct reads (8 main + 4 test sources; adequate at this size, would not scale).  
  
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
  
- ✅ SHA-512 digest and strong-ETag quoting preserved byte-for-byte on the default path.  
- ➕ The `isWeak` branch is **behaviour the old signature could not express**; a strong ETag for a weak request violates the HTTP spec. `W/` matches Spring's own implementation. Consuming the stream is safe — the caller writes the body from its own cached buffer.  
  
### 4.2 📦 Dependency reconciliation (recipes touched none of these)  
  
| Coordinate | Before | After | Why |  
| --- | --- | --- | --- |  
| `repo.spring.io/milestone` | `http://` | **removed** | Log shows `Failed to access maven repository http://repo.spring.io/milestone/` in **both** phases; Maven 3.9 routes plain HTTP to `maven-default-http-blocker`. Boot 4.0.10 is GA on Central. |  
| `org.codehaus.groovy:groovy-all` | 2.4.16 + pin | **`org.apache.groovy:groovy`, test scope, BOM-managed 5.0.8** | Groovy 2.4 cannot read class-file v69; groupId moved at Groovy 4. Pin **deleted**, not re-pinned. Scope narrowed — no main source is Groovy. |  
| `spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** | Spock 1.x is a JUnit 4 runner, Groovy-2.4-only. Its now-dead `groovy-all` / `junit` exclusions were dropped. |  
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Spock 1.x's mocking backend only; Spock 2 uses byte-buddy 1.17.8. cglib 3.1's bundled ASM cannot parse JDK 25 bytecode — and it was shipping in the jar. Verified unreferenced across `src/`. |  
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | Predates JDK 25. `-jre` classifier retained deliberately — a bare `33.8.0` does not exist on Central. |  
| `commons-io` | 2.4 | **2.22.0** | Newest on Central; not BOM-managed. `FileUtils.ONE_MB` unchanged. |  
| `spring.version` property | `4.1.1.RELEASE` | **removed** | Dead since the Boot parent arrived — referenced by nothing, a stale trap for the next reader. |  
  
- ✅ **No explicit version remains on any BOM-managed coordinate.** The only pins left are `guava`, `commons-io` and `spock.version` — none of which Boot 4.0.10 manages.  
  
### 4.3 🧪 The dead test suite — revived  
  
- 📉 **Baseline: 0 tests.** `test-inventory/` empty, `test-reports/` empty, and the prior `target/test-classes/` contained **no `DownloadControllerSpec.class`** — proof the spec had never been compiled, let alone run.  
- 🔍 **Cause 1 — nothing compiled it.** Neither the original pom nor either recipe declared a Groovy compiler, so `src/test/groovy` was not a source root. Bound `gmavenplus-plugin:5.1.0` `compileTests`, declared **after** `maven-compiler-plugin` so `default-testCompile` wins the intra-phase ordering race (the spec references the Java fixtures `FileExamples` / `FileStorageStub`). `targetBytecode` = `${java.version}`.  
- 🔍 **Cause 2 — Surefire could not see it.** The file is `DownloadControllerTest.groovy` but the class is `DownloadControllerSpec`, and Surefire matches on **class** name. Added `**/*Spec.java` beside the two defaults.  
- ✅ **Result: `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`** — covering 200/404/304, ETag match + mismatch, `If-Modified-Since` in all three orderings, `HEAD` with and without cache, `Content-Length`, `Content-Type`.  
  
### 4.4 🐛 Latent defect fixed — `logback.xml` (deferred by iteration 70, actioned here)  
  
The root logger nested an **unnamed** `<appender>`, which Logback rejects outright:  
  
```  
ERROR in ch.qos.logback.core.joran.action.AppenderAction - Missing attribute [name]. See element [appender] near line 9  
WARN  in …ImplicitModelHandler - Ignoring unknown property [encoder] in [ch.qos.logback.classic.Logger]  
```  
  
The root logger ended up with **no appender, so the service emitted no logs at all.** Pre-existing — `AppenderAction` has required `name` since Logback 1.x, so this was equally broken on the 1.1.x baseline.  
  
```diff  
+    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">  
+        <encoder><pattern>…</pattern></encoder>  
+    </appender>  
     <root level="DEBUG">  
-        <appender class="ch.qos.logback.core.ConsoleAppender">  
-            <encoder><pattern>…</pattern></encoder>  
-        </appender>  
+        <appender-ref ref="CONSOLE"/>  
     </root>  
```  
  
- ✅ Both Joran messages gone; the test run now emits `c.n.d.ExistingFile` DEBUG/TRACE lines in the configured pattern. The pattern string itself is unchanged.  
- 🎯 The carry-over asked for this **first**, because runtime verification against a silent service is flying blind.  
  
### 4.5 ♻️ Deprecated-API modernisation  
  
```diff  
- this.tag = Files.hash(target, Hashing.sha512());  
+ this.tag = Files.asByteSource(target).hash(Hashing.sha512());  
```  
  
- 📌 Isolated with `javac -Xlint:deprecation` as the build's **only** deprecation warning (`FileSystemPointer.java:22`) — the same warning both recipe phases logged. Guava's documented replacement, identical digest, covered by the ETag specs. **The build now compiles warning-free.**  
  
### 4.6 ✅ Resolved-stack consistency (from `mvn dependency:list`, not from the pom)  
  
- Spring Framework **7.0.11** across all 9 declarations · Boot **4.0.10** · Tomcat embed **11.0.27** · JUnit **6.0.3** · Groovy **5.0.8** · Spock **2.5-groovy-5.0** · logback **1.5.38** · assertj **3.27.7** · xmlunit **2.10.4** · json-smart **2.6.1** · byte-buddy **1.17.8** · Mockito **5.20.0** (the Boot-phase `DependenciesInUse` table had caught the old **1.10.19** still in use).  
- 🧭 **Jakarta-only:** `jakarta.servlet-api:6.1.0`, `jakarta.annotation-api:3.0.0`, `jakarta.activation:2.1.4`, `jakarta.xml.bind:4.0.5`, `micrometer-jakarta9`. `grep -rn "javax\." src/` → **no matches**. No mixed javax/jakarta artifact anywhere in the graph.  
- 📦 Jackson resolves **3.1.8 under `tools.jackson.core`**; only `jackson-annotations:2.21` remains on the 2.x lineage (BOM-managed compatibility artifact).  
  
### 4.7 📂 Files changed  
  
| File | Change | By |  
| --- | --- | --- |  
| `pom.xml` | Repo removed · 7 reconciliations · gmavenplus + Surefire includes | 🤖 + 🧑‍💻 |  
| `MainApplication.java` | `new Integer("1234")` → `Integer.valueOf` | 🤖 |  
| `DownloadController.java` | Redundant single-constructor `@Autowired` removed | 🤖 |  
| `FileSystemPointer.java` | Guava deprecation (§4.5) | 🧑‍💻 |  
| `logback.xml` | Root appender fixed (§4.4) | 🧑‍💻 |  
| `Sha512ShallowEtagHeaderFilter.java` | Spring 7 extension point (§4.1) | 🧑‍💻 |  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### 🤖 Self-reported by OpenRewrite  
  
| Phase | `Estimate time saved` | Distinct leaf changes |  
| --- | --- | --- |  
| Java 25 | **1h** | 6 |  
| Spring Boot 4.0 | **2h 32m** | 8 |  
| **Total** | **≈ 3h 32m** | **14** |  
  
### 🧠 Reasoned estimate including the backstop  
  
| Work | Est. manual effort |  
| --- | --- |  
| 🤖 Recipe-covered rewrites (parent/property/starter/plugin, 2 source modernisations, duplicate-dep cleanup) | ~2–3 h |  
| 🧑‍💻 Dependency reconciliation — 7 coordinate decisions, each verified against Central; diagnosing *why* Groovy 2.4 / cglib 3.1 are unusable on JDK 25 | ~4–6 h |  
| 🧑‍💻 Spring 7 API change — locating the replacement hook in the jar, getting `isWeak` semantics right | ~1–2 h |  
| 🧑‍💻 Test revival — two independent root causes plus intra-phase plugin ordering | ~3–5 h |  
| 🧑‍💻 logback + deprecation + resolved-stack audit | ~1–2 h |  
| **Total** | **≈ 11–18 h** |  
  
- 📈 The recipes' own 3h 32m captures roughly **a fifth to a third** of the real effort. The rewrites were mechanical; the expensive work was diagnosis — three of the five backstop items were **pre-existing defects the upgrade merely exposed**, not upgrade breakage.  
  
---  
  
## 6. 📝 Next Steps  
  
All items are **non-blocking**; none prevented this iteration from completing.  
  
### 6.1 🚨 Process risk — escalate first  
  
- 🚨 **Commit `73556be` discarded iteration 70's entire `pom.xml`** while its source changes survived, forcing a from-scratch re-derivation of 7 dependency decisions. If that reset is part of the harness loop rather than a human action, **it will keep burning a full iteration each time.**  
- 🎯 Pin the reconciled `pom.xml` into the branch (or the carry-over) so the next iteration starts from it.  
  
### 6.2 ⛔ Blocked validation — must move to CI  
  
- 🔐 **CVE scanning on resolved coordinates is impossible in this sandbox — re-probed this iteration, not inherited:**  
  
| Probe | Result |  
| --- | --- |  
| `https://api.osv.dev/v1/query` | `000` (unreachable) |  
| `https://services.nvd.nist.gov/rest/json/cves/2.0` | `000` (unreachable) |  
| `https://repo.maven.apache.org/maven2/` | `200` |  
| `trivy` / `grype` / `osv-scanner` / `dependency-check` / `snyk` | **all ABSENT** |  
  
- 🎯 **Run the scan in CI against the *resolved* coordinates** (`mvn dependency:list`), never the declared ones.  
- ⚠️ **3 of the 4 injected learnings do not apply here and were deliberately not acted on:** a `jackson-bom.version` override would have **no effect** (this project is on the `tools.jackson` 3.x lineage, not the `com.fasterxml.jackson.core` 2.x advisories); "bump Boot to 3.5.x for Spring 6.2" is **already surpassed** (Boot 4.0.10 / Spring 7.0.11); `logback` / `assertj` / `xmlunit2` / `json-smart` overrides are redundant because Boot 4.0.10 **already** manages 1.5.38 / 3.27.7 / 2.10.4 / 2.6.1. ✅ The 4th **was** applied — it is why Guava is pinned `33.8.0-jre` rather than a bare `33.8.0`.  
  
### 6.3 🔭 Validation recommended before release  
  
- 🔁 **Re-run the toolkit's post-verification step.** `post_verification: "not_started"`; no `runtime-validation.log` exists, and the toolkit's Spring assertion has never been emitted for this run (§1a).  
- 🔁 **Re-run `mvn -B clean install` on JDK 25 in clean CI.** This run already built from an empty `~/.m2`, but CI should own the gate.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither route depends on it, but no test can prove what external callers send.  
- 📅 **`@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>`** binds via `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. Now **positively confirmed working** — the 3 `If-Modified-Since` specs pass on Spring 7 / JDK 25. Still one deprecation-for-removal from breaking; `Optional<Instant>` / `Optional<ZonedDateTime>` would remove the exposure. Left alone as a behaviour change outside upgrade scope.  
- 🧵 **`spring.threads.virtual.enabled=true`** not enabled for this blocking, download-heavy workload: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first.  
  
### 6.4 📦 Fat-jar packaging — ordering constraint  
  
- ℹ️ `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar. This matches the original build exactly and was left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect, not fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with fat-jar packaging, never after.**  
  
### 6.5 📌 Pin to watch — Spock vs. JUnit Platform major  
  
- ⚠️ Spock `2.5-groovy-5.0` is published against `junit-bom:5.14.4` (Platform 1.14) but runs here on Boot-managed **JUnit 6.0.3** — a platform major it was not compiled against. All 12 specs pass, but neither project certifies the pairing.  
- ✅ **Re-checked on Central this iteration:** `<release>` for `spock-core` is `2.5-groovy-6.0`; `2.5` is the newest line and **no Spock release yet declares JUnit Platform 6 support**. `2.5-groovy-5.0` is the correct variant because the Boot BOM manages Groovy **5.0.8**.  
- 🚫 Do **not** react by pinning `junit-jupiter.version` back to 5.x — that drags `spring-test` 7.0.11 off its own tested platform. Prefer a newer Spock when one ships.  
  
### 6.6 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — architecture, not migration. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Now correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.web.filter` package purely to reach a `protected` method. Promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Pruning the redundant `org.springframework:*` declarations — 7 of the 9 are removable**, since `spring-boot-starter-webmvc` transitively supplies `spring-core`, `spring-context`, `spring-web`, `spring-beans`, `spring-webmvc`, `spring-aop`, `spring-expression`. ⚠️ **`spring-context-support` is NOT in that set and must stay**; **`spring-test` must also stay** (excluded from `spring-boot-starter-test`). Purely cosmetic — **an iteration that prunes all 9 will break the build.**  
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`**, so the `**/*Spec.java` Surefire include reads as obvious rather than arbitrary (§4.3).  
- 🧹 **`commons-codec` is declared but unused** — no hits for `codec` / `DigestUtils` / `Base64` in `src/`; all hashing goes through Guava. Removal candidate, but BOM-managed at 1.19.0 so not stale.  
- 🧹 **Delete the unused `Integer temp`** local in `MainApplication.main` — dead in the original, correctly de-deprecated by the recipe, still pointless.  
- 🤖 **Re-index CodeKB for this module** — no `mcp__codekb__*` tools were available (§3).  
  
### 6.7 ⬆️ Spring Boot line  
  
- 📍 On **4.0.10**. **Re-verified against Central this iteration:** the `4.0` line is `4.0.0` … `4.0.10` — **no `4.0.11`** — so this is still the latest patch of the selected track, mapping to Spring Framework 7.0.  
- 📈 Later lines exist (`4.1.0`–`4.1.3`, `4.2.0`). Moving up was **deliberately not done**: the 4.0 line builds, is internally consistent, and standing guidance is to avoid gratuitous bumps. Revisit if 4.0 leaves support or if §6.2's CVE scan forces it.  
  
---  
  
## ✅ Verification Results  
  
| Check | Result |  
| --- | --- |  
| `mvn -B clean install` (Corretto 25.0.5.1) | ✅ **BUILD SUCCESS** |  
| Compilation errors | ✅ **0** |  
| Compiler warnings (`-Xlint:deprecation`) | ✅ **0** |  
| Malformed-model warnings (duplicate `spring-test`) | ✅ **0** (was 1 per recipe scan) |  
| Main / test sources compiled | ✅ 8 Java · 3 Java + 1 Groovy (Groovy 5.0.8, bytecode 25) |  
| Tests | ✅ **12 run, 0 failures, 0 errors, 0 skipped** |  
| Logback configuration errors | ✅ **0** (was 1 ERROR + 1 WARN) |  
| Effective Spring Framework | ✅ **7.0.11** — target reached (toolkit assertion absent; see §1a) |  
| `javax.*` EE references in `src/` | ✅ **none** |  
| Mixed javax/jakarta artifacts | ✅ **none** |  
| Fabricated / unresolvable coordinates | ✅ **none** — resolved from an empty `~/.m2` |  
| Artifact produced | ✅ `target/download-server-0.0.1-SNAPSHOT.jar` |  
  
## 🧪 Test Integrity  
  
- ✅ **No test deleted, commented out, disabled, skipped, or excluded.** No `@Ignore` / `@Disabled`, no `skipTests`, no Surefire exclude.  
- ✅ **No assertion relaxed.** `DownloadControllerTest.groovy` is **byte-for-byte unchanged (0 diff lines)** — all 12 specs assert exactly what they asserted before.  
- ➕ Surefire `<includes>` was **widened, never narrowed**, and Groovy compilation was **added**, so the suite executes for the first time: **0 tests → 12 passing**.  
- 📌 The single test-source edit is `Sha512ShallowEtagHeaderFilter.java` (§4.1) — a fixture, not a test. It was required by the upgrade itself (the Spring 7 signature) and asserts nothing.  
  
- ℹ️ Changes are left **uncommitted** in the working tree for the harness's commit / PR step (`pullrequest_submission: "not_started"`).

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 18 minute(s)
- ⏳ Estimated time saved: 17 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 6.149164  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
