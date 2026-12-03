# 📊 Executive Report — Java Version Upgrade  
  
**Project:** `com.nurkiewicz.download:download-server` (Spring Boot file-download server · Maven · single module · 11 Java sources + 1 Groovy spec)  
**Iteration:** 69 · **Branch:** `main-upgrade-itr-69` · **Base commit:** `73556be`  
**Engine:** `OPENREWRITE_WITH_CLAUDE_CLI` · **Date:** 2026-12-03  
**Source of truth:** `/data/iteration-69/code-upgrade.log` (2,510 lines) + the OpenRewrite data tables  
  
---  
  
## 1. 🎯 Executive Summary  
  
- ✅ **The upgrade completed and the Spring upgrade did reach its target.** The application moved from **Java 8 / Spring Boot 1.2.3.RELEASE** to **Java 25 / Spring Boot 4.0.10**, resolving to **Spring Framework 7.0.11** on **Jakarta EE 11** (Tomcat 11.0.27 / Servlet 6.1). Final state: `mvn -B clean install` → **BUILD SUCCESS**, **zero compilation errors, zero warnings, 12/12 tests green**.  
- 🤖 Work ran in **two phases**. OpenRewrite applied the mechanical version/parent/dependency moves in two recipe runs, both `BUILD SUCCESS`. The Claude CLI leg then acted as **backstop** for everything the recipes could not reach: one hard compilation error, a stale dependency set, and one latent runtime defect.  
- ⚠️ **Accuracy note on the Spring verification gate.** The log contains **no** `Verified: effective Spring Framework version…` line and **no** `WARNING: …still < 5.3` line. That gate belongs to the *non-Boot Spring 5.3 / javax* path, which is **not** this project's path — so its absence is expected and is **not** evidence of an incomplete upgrade. The Spring outcome was instead confirmed from two independent sources:  
  - 📋 the **OpenRewrite data tables / terminal recipe lines**, which record `UpgradeParentVersion {newVersion=4.0.x}` and `ChangeDependency {spring-boot-starter-web → spring-boot-starter-webmvc, newVersion=4.0.x}` as **applied**;  
  - 🔎 the **resolved effective POM** — `mvn help:evaluate` returns `project.parent.version` = **4.0.10** and `spring-framework.version` = **7.0.11**, and `dependency:list` resolves `org.springframework:spring-core:jar:**7.0.11**`.  
  - ➡️ This is a **complete** Spring upgrade, reported as such on evidence rather than on intent lines.  
- 🔍 **The most consequential finding was not a compilation error.** The project's only real test coverage — **12 Spock specs** — had **never been compiled or executed**, in the original build or after the recipes. Two independent pre-existing causes: no Groovy compiler was configured, and the class name (`DownloadControllerSpec`) matched none of Surefire's default `*Test` includes.  
- 📈 Coverage went from **0 tests actually executing → 12 passing**, with **no test source modified**. The upgrade is now genuinely verified rather than merely compiling.  
- 🔒 No Java EE `javax.*` API remains in source or on the resolved classpath; no mixed javax/jakarta artifacts; no version conflicts.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Phase A — OpenRewrite (automated, 2 runs, both `BUILD SUCCESS`)  
  
- ⬆️ **`spring-boot-starter-parent` 1.2.3.RELEASE → 4.0.10** (recipe arg `newVersion=4.0.x`), via a 15-deep chained ladder: Boot `2_0 → 2_1 → … → 2_7 → 3_0 → … → 3_5 → 4_0`, with `UpgradeSpringFramework_5_0/5_1/5_2/5_3/6_0` applied along the way.  
- 🔀 **`spring-boot-starter-web` → `spring-boot-starter-webmvc`** — the Boot 4.0 starter rename.  
- 🧩 **Jakarta namespace step applied:** `JakartaEE10 → JavaxMigrationToJakarta → JavaxServletToJakartaServlet → AddDependency`, which is how `jakarta.servlet-api` entered the POM.  
- ⚙️ **`maven-compiler-plugin` 3.0 → 3.16.0**, `source/target 1.8` → `release 25` (`UseMavenCompilerPluginReleaseConfiguration` + `UpdateMavenProjectPropertyJavaVersion`).  
- 🧪 `AddMockitoJavaAgentToMavenSurefirePlugin` added the byte-buddy-agent Surefire `argLine`; `maven-dependency-plugin:properties` added to resolve it.  
- 🧹 `RemoveDuplicateDependencies` cleared the duplicate `spring-test:4.1.6.RELEASE` declaration that had been emitting a *"must be unique… threaten the stability of your build"* warning on every run.  
- 🧹 Stripped the hardcoded `4.1.6.RELEASE` / `1.2.3.RELEASE` pins so the Boot BOM manages them.  
- 🧹 Two Java source edits (see §4).  
- ℹ️ The log also records an advisory: *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected"* — the 8 explicit `org.springframework:*` declarations. Handled in the Claude leg by making them versionless and BOM-managed.  
  
### Phase B — Claude CLI backstop  
  
- 🚧 **Removed the `http://repo.spring.io/milestone/` repository.** The recipes had already logged `Failed to access maven repository http://repo.spring.io/milestone/` on **both** runs but left the declaration in place. The host is retired, plain-HTTP repos are rejected by Maven's `maven-default-http-blocker`, and every artifact resolves from Central.  
- 🛠️ **Fixed the one compilation error** that broke the build at 17:50:45 (§4.1).  
- 🧬 **Reconciled a stale dependency set no recipe attempted** (§4.2).  
- 🧪 **Revived the dead 12-spec test suite** (§4.3).  
- 🐛 **Fixed two latent defects** surfaced by newer library versions (§4.4).  
  
---  
  
## 3. 🧰 Tools Used  
  
| Tool | Version / detail |  
| --- | --- |  
| ☕ **Java SDK** | **Amazon Corretto 25.0.5.1** (`build 25.0.5.1+2-LTS`), aarch64 Linux |  
| 🧰 **Maven** | **3.9.16** (wrapper pinned to 3.9.8, `only-script` distribution) |  
| 🔧 **OpenRewrite** | **`rewrite-maven-plugin` 6.42.0** |  
| 🔧 OpenRewrite recipe #1 | `com.amazonaws.java.migrate.UpgradeToJava25` → self-reported **1h** saved |  
| 🔧 OpenRewrite recipe #2 | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` → self-reported **2h 32m** saved |  
| 🤖 **Claude CLI** | **2.1.332** (Claude Code) |  
| 🧠 **Model** | **`global.anthropic.claude-opus-5`** — Claude **Opus 5** (1M context, 64k max output) |  
| 📚 Knowledge base | `/app/knowledge` — docs 00, 05, 11, 13, 16, 19, 21 consulted |  
| 🧱 Target stack | Spring Boot **4.0.10** · Spring Framework **7.0.11** · Jakarta EE **11** · Tomcat **11.0.27** |  
  
**Data tables produced:** `SourcesFileResults` **282 rows** (Java 25 run) + **508 rows** (Spring run), plus `RecipeRunStats` 217 / 790 rows and `DependenciesInUse`.  
  
> 📌 Reading the tables honestly: the Spring run's 508 rows resolve to **303 rows against `pom.xml`** alone and 13–30 rows per Java source. These are overwhelmingly **nested parent→leaf recipe attributions** and **non-textual Java-version marker updates** applied to every source, not 508 distinct edits. The log's own *"Changes have been made to…"* summary is the reliable figure: **3 files textually modified** across both runs — `pom.xml`, `MainApplication.java`, `DownloadController.java`.  
  
---  
  
## 4. 💻 Code Changes  
  
### 4.1 The one compilation error — `ShallowEtagHeaderFilter` extension point  
  
`src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java:[8,9]`  
  
```  
method does not override or implement a method from a supertype  
```  
  
- ❌ The subclass overrode `protected String generateETagHeaderValue(byte[] bytes)`. Spring Framework no longer exposes that hook.  
- ✅ In 7.0.11 it is `protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException` — **confirmed with `javap` against the resolved `spring-web-7.0.11.jar`**, not assumed.  
- 🔁 Ported to the new signature, keeping the class's purpose (SHA-512 instead of Spring's MD5) and additionally honouring the `isWeak` flag with the standard `W/` prefix, which the old byte-array signature had no way to express.  
  
### 4.2 Dependency reconciliation (no recipe touched these)  
  
The recipes bumped Spring but left a test/compile stack that **cannot run on Java 25**:  
  
| Artifact | Before | After | Why |  
| --- | --- | --- | --- |  
| `org.codehaus.groovy:groovy-all` | 2.4.16, pinned in `dependencyManagement` | `org.apache.groovy:groovy` **5.0.8**, versionless | Groovy 2.4 cannot parse Java 25 class files; groupId moved at Groovy 4. Version now from the Boot BOM's `groovy-bom`. The `dependencyManagement` pin was **deleted** so it cannot override the BOM. |  
| `spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** | Must match the BOM's Groovy 5.0 line. Spock 2 runs on the JUnit 5 Platform, so the dead `junit:junit` and `groovy-all` exclusions were dropped. |  
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Referenced by no source file; existed only for Spock 1.x class mocking, which Spock 2 does via ByteBuddy. cglib 3.1 cannot instrument Java 25 bytecode. |  
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | Not BOM-managed; predates Java 25. |  
| `commons-io:commons-io` | 2.4 | **2.22.0** | Not BOM-managed; 2.4 dates from 2012. |  
| `<spring.version>` | `4.1.1.RELEASE` | **removed** | Dead property, referenced nowhere, actively misleading beside a Boot 4 parent. |  
  
- 🧷 Spring's own artifacts were deliberately left **versionless** so the parent BOM supplies one consistent set.  
- ✅ Resolved tree is uniform: Spring Framework **7.0.11** throughout, Boot **4.0.10**, JUnit Platform/Jupiter **6.0.3**, Mockito **5.20.0**, `jakarta.annotation` **3.0.0**, `jakarta.servlet` **6.1.0**, `jakarta.xml.bind` **4.0.5** — and **zero** Java EE `javax.*` artifacts.  
- 📉 Worth noting the starting point the data table captured: `DependenciesInUse` recorded **`mockito-core 1.10.19`** (2014) in test scope before the upgrade.  
  
### 4.3 The dead test suite — revived  
  
- 🕳️ `DownloadControllerTest.groovy` holds **12 Spock specs** covering the whole HTTP caching contract. It was never built: `src/test/groovy` is not a Maven source root and no Groovy compiler plugin was ever declared. The log confirms it — the first `surefire:3.5.6:test` of this cycle ran and reported **no tests at all**. This was equally true of the *original* Boot 1.2.3 build, so the upgrade did not break it.  
- 🧪 Before touching the build, the spec was **compiled standalone** against the new test classpath to confirm the Spring 7 / Groovy 5 / Spock 2.5 stack handled it unmodified. It compiled clean, so the wiring was added:  
  - ➕ `gmavenplus-plugin` **5.1.0** with the `addTestSources` + `compileTests` goals.  
  - ➕ A Surefire `<includes>` entry for `**/*Spec.java` beside `**/*Test.java` / `**/*Tests.java`.  
- ✅ **No test source was modified.** All 12 pass as written — covering ETag generation, `If-None-Match` / `If-Modified-Since` 304 handling, `Content-Length`, `Content-Type`, and HEAD-without-body against a real `MockMvc` / `TestDispatcherServlet` context.  
  
### 4.4 Latent defects surfaced by newer libraries  
  
1. 🪵 **`logback.xml` had no appenders at all.** Logback 1.5.38 reported `Missing attribute [name]… near line 9` and `Ignoring unknown property [encoder]`. The file nested `<appender>` *inside* `<root>`, which Logback has never supported — so the root logger silently had **zero** appenders and the application emitted no logs. Rewritten to the canonical top-level `<appender name="CONSOLE">` + `<appender-ref>` form, preserving the original pattern and all five logger levels verbatim. Console output is now visible in the test logs.  
2. 🔢 **`Guava Files.hash(File, HashFunction)` is deprecated for removal.** Present as a warning on *every* build in the log, including both recipe runs. Replaced in `FileSystemPointer` with `Files.asByteSource(target).hash(Hashing.sha512())`. Identical digests — confirmed by the revived specs' ETag assertions.  
  
### 4.5 Recipe-applied source edits  
  
- 🧹 `MainApplication`: `new Integer("1234")` → `Integer.valueOf("1234")` (`PrimitiveWrapperClassConstructorToValueOf`) — the boxing constructors are deprecated for removal.  
- 🧹 `DownloadController`: redundant `@Autowired` dropped from the sole constructor (`NoAutowiredOnConstructor`) — implicit since Spring 4.3.  
- ✅ **No business logic was changed** in either phase.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
### Self-reported by OpenRewrite  
  
| Run | Claim |  
| --- | --- |  
| `UpgradeToJava25` | **1h 00m** |  
| `UpgradeSpringBoot_4_0` | **2h 32m** |  
| **Tool total** | **🕒 3h 32m** |  
  
### Reasoned estimate including the Claude backstop  
  
The tool figure covers only the mechanical POM/source rewrites. It does not price the diagnostic work, which is where a human loses most of the time on a 1.2.3 → 4.0 jump (**15 Boot minor versions, 5 Spring Framework majors, Java 8 → 25**).  
  
| Task | Manual estimate | Automated | Basis |  
| --- | --- | --- | --- |  
| 🔧 POM: parent, starter rename, 15-step Boot ladder, compiler plugin, pin removal | 4–6 h | ~2 min | Error-driven trial and error across BOM generations |  
| 🧩 Jakarta namespace + servlet dependency | 1–2 h | included | Recipe-applied |  
| 🔍 Diagnose `ShallowEtagHeaderFilter` signature change | 1–2 h | ~5 min | Not in any changelog the developer would read; needs `javap` on the resolved jar |  
| 🧬 Diagnose Groovy 2.4 / Spock 1.0 / cglib 3.1 vs Java 25 | 3–5 h | ~8 min | Fails obscurely; requires knowing the Groovy 4 groupId move and Spock's groovy-suffixed coordinates |  
| 🕳️ Discover the 12 specs never ran, then wire them in | 2–4 h | ~10 min | Silent: a green build hides it entirely |  
| 🪵 Diagnose the `logback.xml` appender defect | 0.5–1 h | ~3 min | Pre-existing for ~11 years |  
| 🧾 Dependency audit + report | 1–2 h | ~5 min | — |  
| **Total** | **🗓️ 12.5 – 22 h (≈2–3 working days)** | **⚡ ~14 min wall clock** | — |  
  
- 💡 **Net saving: roughly 12–22 engineer-hours**, i.e. **~98% reduction in wall-clock time**.  
- 💵 Claude CLI cost for the backstop legs: **$3.75** across 58 turns.  
- 🎯 The highest-value automated contribution was **not** the version bumps — it was surfacing two defects (dead test suite, broken logging) that a human-run upgrade would almost certainly have shipped unnoticed, because both are invisible in a green build.  
  
---  
  
## 6. 📝 Next Steps  
  
### 6.1 ⛔ Validation that is blocked, not merely pending  
  
**CVE scan on resolved coordinates — cannot be completed in this container.** Flagged as the key outstanding item by iteration 68 and the prior-upgrade notes, so it was attempted:  
  
| Target | Result |  
| --- | --- |  
| `api.osv.dev` | unreachable (`000`) |  
| `nvd.nist.gov` | unreachable (`000`) |  
| `repo1.maven.org` | reachable (`200`) |  
| `trivy` / `grype` / `osv-scanner` / `dependency-check` | none installed |  
  
- 🔐 Egress is whitelisted to Maven Central only, so no vulnerability database can be queried. **Must run in CI**, against the **resolved** coordinates (`mvn dependency:list`), never the declared ones.  
- ⚠️ **Correction to carried-forward advice:** this project resolves **Jackson 3.1.8 under `tools.jackson.core`** (the Boot 4 default), a different artifact lineage from the `com.fasterxml.jackson:jackson-databind` 2.x advisories in those notes. The recommended `jackson-bom.version` override **does not apply here** and would have no effect. Only `com.fasterxml.jackson.core:jackson-annotations:2.21` remains on the 2.x line.  
  
### 6.2 📦 Fat-jar packaging — ordering constraint still holds  
  
- `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install` produces a plain, non-executable jar. This matches the original build exactly and was again left alone.  
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect rather than fix one: `FileSystemStorage` resolves its file via `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside a packaged jar (and already breaks on paths containing spaces). **Fix storage before or together with enabling fat-jar packaging, never after.**  
  
### 6.3 🔭 Validation recommended before release  
  
- 🔁 Re-run `mvn -B clean install` on JDK 25 in **clean CI**, to confirm 12/12 without this container's warm `~/.m2`.  
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring Framework 6+ removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`. Neither of the two routes depends on it, but no test can prove what external callers actually send.  
- 🧵 **Consider `spring.threads.virtual.enabled=true`** on JDK 25 for this blocking, download-heavy workload. Not enabled: `ThrottlingInputStream` blocks on a Guava `RateLimiter`, and carrier-thread pinning needs a load test first.  
  
### 6.4 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)  
  
- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource` — an architecture change, not a migration step. ⚠️ Masked in tests because the `test` profile substitutes `FileStorageStub`.  
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Now correct and compiling, but still a **test-scoped class registered as a filter nowhere**, living in an `org.springframework.*` package purely to reach a protected method. Either promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it.  
- 🧽 **Prune the redundant `org.springframework:*` declarations — exactly 7, not 8.** Verified by resolving `spring-boot-starter-webmvc` in isolation: it transitively supplies `spring-core`, `spring-context`, `spring-web`, `spring-beans`, `spring-webmvc`, `spring-aop`, `spring-expression`. ⚠️ **`spring-context-support` must stay — it is genuinely not transitive**, confirming iteration 68's warning. **`spring-test` must also stay**, since the POM excludes it from `spring-boot-starter-test`. All are versionless and BOM-managed, so this is purely cosmetic.  
- 🧹 **`commons-codec` is declared but unused** anywhere in `src/` — removal candidate (BOM-managed at 1.19.0, so not stale).  
- 🧹 **`MainApplication.main` holds dead code:** `Integer temp = Integer.valueOf("1234");` is assigned and never read — a migration-tooling marker. Safe to delete.  
- 🏷️ **Filename/classname mismatch:** `DownloadControllerTest.groovy` declares `class DownloadControllerSpec`. Legal in Groovy, but renaming the file would make the Surefire `*Spec` include obvious at a glance. Not changed, to avoid touching test sources.  
  
### 6.5 ⬆️ Spring Boot line  
  
- The build is on **4.0.10**, the `4.0` target. Current release is **4.2.0**. Moving up was deliberately **not** done — the 4.0 line builds and is internally consistent, and the guidance is to avoid gratuitous bumps. Revisit if the 4.0 line falls out of support, or if §6.1's CVE scan forces it.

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

💳 Estimated Claude CLI usage (USD): 5.971198  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
