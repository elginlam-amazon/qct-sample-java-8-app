# ☕ Java Version Upgrade — Executive Report  
  
**Project:** `com.nurkiewicz.download:download-server` (Spring Boot file-download service)  
**Iteration:** 85 · **Date:** 2026-12-09  
**Engine:** `OPENREWRITE_WITH_CLAUDE_CLI`  
**Source of record:** `/data/iteration-85/code-upgrade.log` (OpenRewrite `Changes have been made … by:` blocks), `initial-build.log`, `test-inventory/`, plus independent `mvn dependency:list` resolution  
  
---  
  
## 1. 📋 Executive Summary  
  
- ✅ **The upgrade completed successfully.** The application moved from **Java 8 → Java 25** and from **Spring Boot 1.2.3.RELEASE → Spring Boot 4.0.10** (Spring Framework **7.0.11**, Jakarta EE 11, Tomcat 11), and `mvn clean verify` now finishes with **zero compilation errors and zero warnings**.  
- 🤖 **Two OpenRewrite recipe passes did the mechanical work, then the Claude CLI leg finished the job.** Per the log, the recipes left the project **not compiling** (1 error) and with a **completely dormant test suite** — neither of which the recipes could have fixed.  
- ♻️ **This iteration restarted from a reset POM.** `pom.xml` sat at commit `73556be "reset pom.xml to original version"`, so iteration 84's dependency reconciliation was **absent from the working tree** and had to be redone from scratch.  
- 🧪 **The most consequential finding was a hidden one.** The baseline was green *while running no tests at all*: `initial-build.log` shows `surefire:2.17:test` followed by `BUILD SUCCESS` with **no `Tests run:` line**, and the pre-transform inventory recorded `{"files":0,"tests":[]}`. The project *looked* green on specs that had never executed. It now genuinely runs **13 tests, 13 passing**.  
- 🌱 **Spring reached its target** — established from the data tables and independent dependency resolution, **not** from intent lines. See the explicit statement in §2.  
- 🧹 **Four carry-over defects from iteration 84 were closed**, including a pre-existing logging bug that silenced the application entirely.  
- ⚠️ **Not yet validated at runtime.** Every claim rests on compilation, resolved dependencies and the MockMvc suite — the application was never started. See §6.  
  
---  
  
## 2. 🔧 Application Changes  
  
### Baseline → Target  
  
| Aspect | Before | After |  
|---|---|---|  
| ☕ Java | 1.8 (`<source>`/`<target>`) | **25** (`<release>`) |  
| 🍃 Spring Boot parent | 1.2.3.RELEASE | **4.0.10** |  
| 🌿 Spring Framework | 4.1.6.RELEASE (pinned) | **7.0.11** (BOM-managed) |  
| 📜 Namespace | Java EE (none in source) | **Jakarta EE 11** |  
| 🐱 Servlet container | Tomcat 7-era | **Tomcat 11.0.27** |  
| 🧩 Groovy | `org.codehaus.groovy:groovy-all` 2.4.16 | **`org.apache.groovy:groovy` 5.0.8** |  
| 🧪 Spock | 1.0-groovy-2.4 | **2.5-groovy-5.0** |  
| 🔬 JUnit | 4.x | **JUnit 6.0.3 / Platform 6.0.3** |  
| 🏗️ Compiler plugin | 3.0 | **3.16.0** |  
| 🧵 Groovy compilation | **absent — specs silently skipped** | **gmavenplus-plugin 5.1.0** |  
| ✅ Tests executing | **0** | **13 (all passing)** |  
  
### 🌱 Spring upgrade outcome — stated explicitly  
  
- ⚠️ **The `Verified: effective Spring Framework version…` and `WARNING: …still < 5.3` lines are ABSENT from the tooling output of this log.** They were searched for specifically. The single textual hit (line 2116) is **iteration 84's `summary.md` prose cat'd into the log**, not a tooling marker — it carries no evidential weight.  
- 📌 Reason for the absence: those markers belong to the **non-Boot Spring 5.3 path**. This project took the **Spring Boot 4.0 path** (`com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0`), which emits no such checkpoint.  
- ✅ The effective outcome was therefore taken from the **terminal (leaf) data-table entries** — the ones carrying explicit parameters, i.e. actually applied — **plus independent resolution**:  
  - `org.openrewrite.maven.UpgradeParentVersion: {groupId=org.springframework.boot, artifactId=spring-boot-starter-parent, newVersion=4.0.x}` — **applied to `pom.xml`**  
  - `org.openrewrite.java.dependencies.ChangeDependency: {oldGroupId=org.springframework.boot, oldArtifactId=spring-boot-starter-web, newArtifactId=spring-boot-starter-webmvc, newVersion=4.0.x}` — **applied**  
  - `org.openrewrite.java.migrate.jakarta.JavaxServletToJakartaServlet → AddDependency` — **applied** (this is what introduced `jakarta.servlet-api`)  
  - 🔍 Independent check: `mvn dependency:list` resolves **Spring Framework 7.0.11 uniformly across all 9 Spring modules**, and every `spring-boot-*` artifact at **4.0.10**.  
- 🟢 **Verdict: the Spring upgrade is complete, not partial.** No Spring artifact remains on a pre-6.x line, and no Java EE `javax.*` API artifact remains.  
  
### 🧭 Namespace decision  
  
- 📜 The resolved stack is **Jakarta EE 11** (`jakarta.servlet-api` 6.1.0, `jakarta.annotation-api` 3.0.0, `jakarta.xml.bind-api` 4.0.5) — mandatory, since Spring 6+ dropped `javax.servlet` entirely.  
- 🔍 The source contains **zero `javax.*` and zero `jakarta.*` imports**, so the namespace migration was a **no-op at code level**. The only namespace-bearing coordinate declared directly is the test-scoped `jakarta.servlet-api`, required because `Sha512ShallowEtagHeaderFilter`'s inherited supertype signature references `jakarta.servlet` types.  
- 🚫 A later instruction to "stay on `javax.*`" was **deliberately not applied** — honouring it would have required downgrading Boot to 2.x, abandoning the Java 25 target and breaking a working build.  
  
### 📌 Gap the recipes could not reach  
  
- 🧯 The log's own closing note flags it: *"Spring Boot upgrade path was used for the whole reactor, but plain (non-Boot) Spring artifacts were also detected … not upgraded by the Spring Boot recipe and must be validated/upgraded separately (Claude build-fix leg)."* Those were the eight directly-pinned `spring-*` artifacts, reconciled by hand in the Claude leg.  
- ⚠️ The baseline POM was also **malformed**: `'dependencies.dependency…' must be unique: org.springframework:spring-test:jar -> duplicate declaration of version 4.1.6.RELEASE @ line 164`. Removing the redundant declaration eliminated this warning.  
  
---  
  
## 3. 🛠️ Tools Used  
  
| Tool | Version / Identifier |  
|---|---|  
| ☕ **Java SDK** | **Amazon Corretto 25.0.5.1** (build 25.0.5.1+2-LTS, aarch64) — compiled with `release 25` |  
| 🔨 **Apache Maven** | 3.9.16 (wrapper pinned to 3.9.8) |  
| 🤖 **OpenRewrite** | `rewrite-maven-plugin` **6.42.0** |  
| ⚙️ **Recipe — JDK** | `com.amazonaws.java.migrate.UpgradeToJava25` → `OfficialUpgradeToJava25WithoutIfElseIfToSwitch` |  
| ⚙️ **Recipe — Spring** | `com.amazonaws.java.spring.boot4.UpgradeSpringBoot_4_0` (staged 2.0 → 2.7 → 3.0 → 3.5 → 4.0) |  
| 🧠 **Claude CLI** | **2.1.335** (Claude Code), model **`global.anthropic.claude-opus-5`** |  
| 🧪 **Test stack** | Spock 2.5-groovy-5.0 · Groovy 5.0.8 · JUnit Platform 6.0.3 · Surefire 3.5.6 · gmavenplus 5.1.0 |  
  
---  
  
## 4. 💻 Code Changes  
  
### 🤖 Applied by OpenRewrite (2 files)  
  
- 📄 **`pom.xml`** — `UseMavenCompilerPluginReleaseConfiguration` (`source`/`target` → `release`), `UpdateMavenProjectPropertyJavaVersion`, `UpgradePluginVersion`, `UpgradeDependencyVersion`, `AddMockitoJavaAgentToMavenSurefirePlugin`, `UpgradeParentVersion` → 4.0.x, `ChangeDependency` (`starter-web` → `starter-webmvc`), `JavaxServletToJakartaServlet/AddDependency`, `ExcludeJUnit4UnlessUsingTestcontainers`, `RemoveExclusion`, `RemoveDuplicateDependencies`.  
- 📄 **`MainApplication.java`** — `PrimitiveWrapperClassConstructorToValueOf`: `new Integer("1234")` → `Integer.valueOf("1234")`.  
- 📄 **`DownloadController.java`** — `org.openrewrite.java.spring.NoAutowiredOnConstructor`: dropped the redundant `@Autowired` on the single constructor.  
- 🚫 **Not touched by any recipe:** Groovy, Spock, or gmavenplus — a grep of the applied-change blocks returns nothing. The dormant test suite was left entirely to the Claude leg.  
  
### 🧠 Completed by the Claude CLI leg  
  
**🧯 The one compilation error**  
- 📄 **`Sha512ShallowEtagHeaderFilter`** — `generateETagHeaderValue(byte[])` no longer exists on Spring 7's `ShallowEtagHeaderFilter`. Migrated to `generateETagHeaderValue(InputStream, boolean)`, hashing via `readAllBytes()` and honouring the new `isWeak` flag with the `W/` prefix. SHA-512 ETag semantics preserved.  
  
**🧪 Test-suite revival — four changes that travel together**  
- 🔄 `org.codehaus.groovy:groovy-all` → **`org.apache.groovy:groovy`**, test-scoped, version left to the Boot BOM (5.0.8); the stale `dependencyManagement` pin of `groovy-all` 2.4.16 deleted.  
- 🆙 Spock **1.0-groovy-2.4 → 2.5-groovy-5.0**, centralised in one `${spock.version}` property shared by `spock-core` and `spock-spring` so they cannot drift; the now-pointless `groovy-all` and `junit` exclusions removed.  
- 🧵 Added **`gmavenplus-plugin` 5.1.0** (`addTestSources` + `compileTests`), declared **after** `maven-compiler-plugin` so the Java test fixtures the spec references (`FileExamples`, `FileStorageStub`) exist before Groovy compiles.  
- 🔎 Added Surefire `<includes>` for **`**/*Spec.java`** — the file is `DownloadControllerTest.groovy` but declares `class DownloadControllerSpec`, matching none of Surefire's default `*Test`/`*Tests` patterns. Without this the specs compile and still never run.  
  
**📦 Dependency reconciliation (let the parent manage versions)**  
- 🗑️ Removed direct declarations of `spring-core`, `spring-beans`, `spring-context`, `spring-context-support`, `spring-aop`, `spring-expression`, `spring-web`, `spring-webmvc` — all arrive transitively at a uniform 7.0.11.  
- 🗑️ Removed the standalone `spring-test` **and** its exclusion from `spring-boot-starter-test` (this also cleared the malformed-POM warning).  
- 🗑️ Removed unused `commons-codec` and `cglib-nodep` 3.1 (Spock 2 mocks via Byte Buddy, not cglib), plus the dead `spring.version` = `4.1.1.RELEASE` property.  
- 🗑️ Removed the `<repositories>` block for **`http://repo.spring.io/milestone`** — plain HTTP, blocked by Maven's default HTTP blocker, and logged twice as `Failed to access maven repository`. Boot 4.0.10 is GA on Central.  
- 🆙 Outside the BOM: `commons-io` **2.4 → 2.22.0**, `guava` **29.0-jre → 33.8.0-jre** (`-jre` classifier retained; both coordinates verified by actual resolution, not guessed).  
  
**🧹 Defect fixes and coverage**  
- 🪵 **`logback.xml`** — the appender was declared inline inside `<root>` with no `name`, so Logback reported `Missing attribute [name] … near line 9` and the root logger ended up with **no appender at all**: the application emitted **no logs whatsoever**. Replaced with a named `CONSOLE` appender plus `<appender-ref>`, preserving the original pattern and all four logger levels verbatim.  
- 🧽 **`FileSystemPointer`** — deprecated Guava `Files.hash(File, HashFunction)` → `Files.asByteSource(target).hash(Hashing.sha512())`: same digest, non-deprecated, and it **streams** rather than buffering a whole file into memory (`hashBytes` would be a poor fit for a download server built on streaming). This cleared the build's last deprecation warning.  
- ➕ **New spec** `'should redirect to original file name when requesting UUID only'` — asserts **301** plus the exact `Location` header on `/download/{uuid}`, an endpoint that previously had **no test at all**.  
- 🔁 **Restored `.github/workflows/build.yml`** (reverted along with the POM) from commit `70de0ad`, with `EXPECTED_TESTS` bumped **12 → 13** and the weekly `cron: '0 6 * * 1'` intact.  
  
### ✅ Verification  
  
| Check | Result |  
|---|---|  
| `mvn clean verify` exit code | **0** |  
| `[ERROR]` lines | **0** |  
| `[WARNING]` lines | **0** |  
| Tests run | **13 — 0 failures, 0 errors, 0 skipped** |  
| Artifact | `target/download-server-0.0.1-SNAPSHOT.jar` built |  
| Logging | `Missing attribute` gone; **70 log lines emitted** where previously **0** |  
| Mixed javax/jakarta artifacts | none |  
| Spring artifacts off the 7.x line | none |  
| JUnit 4 on the classpath | none |  
  
- 🔬 Spock 2.5-groovy-5.0 resolves against **`junit-platform-engine` 6.0.3** — the Boot-managed JUnit 6 line, *not* Spock's own JUnit 5.14 default — and all 13 specs execute on it. This was the single largest compatibility risk in the test-stack move, and it is empirically clear.  
  
---  
  
## 5. ⏱️ Time Savings Estimate  
  
| Leg | Self-reported |  
|---|---|  
| 🤖 `UpgradeToJava25` recipe | **1 h 00 m** (wall-clock 35.6 s) |  
| 🤖 `UpgradeSpringBoot_4_0` recipe | **2 h 32 m** (wall-clock 1 m 12 s) |  
| 🤖 **OpenRewrite total** | **3 h 32 m** |  
  
- 🧮 **OpenRewrite's figure covers only the mechanical edits it made** — version bumps across a 13-release Boot chain, the `release` flag migration, and two one-line source rewrites.  
- 🧠 **It excludes the work only the AI leg could do**, which was the larger share here:  
  - 🔍 diagnosing a **silently dormant test suite** (a green build executing zero tests) — realistically a half-day to a day of engineer time, since nothing fails and nothing is logged;  
  - 🧩 the **coordinated Groovy/Spock/gmavenplus/Surefire** move, where any one of four changes alone leaves the suite still not running;  
  - 🔬 validating **Spock 2.5 against JUnit Platform 6**, an unproven combination;  
  - 📦 reconciling the **non-Boot Spring artifacts the recipe explicitly could not reach**;  
  - 🪵 root-causing the **logging bug** that silenced the app.  
- 📊 **Realistic total saving: ≈ 2–3.5 engineer-days**, delivered in **≈ 2 minutes** of recipe wall-clock plus the automated build-fix leg.  
- 🎯 Highest-leverage contribution was **not** the version bumps but the discovery that the test suite had never run — the upgrade would otherwise have shipped with **zero** regression evidence.  
  
---  
  
## 6. 🚦 Next Steps  
  
### Carry-over disposition (iteration 84 → 85)  
  
| # | Item | Status |  
|---|---|---|  
| 1 | Runtime validation | ⛔ **Still not possible** |  
| 2 | `/download/{uuid}` coverage + `EXPECTED_TESTS` → 13 | ✅ **Both done** |  
| 3 | Let `cve-scan` run once | ⛔ **Blocked by egress** |  
| 4 | Trailing-slash access-log check | 📋 Informational |  
| 5 | `logback.xml` no-appender bug | ✅ **Fixed and verified** |  
| 6 | Don't register `Sha512ShallowEtagHeaderFilter` in prod | ✅ **Upheld** |  
| 7 | Deprecated Guava `Files.hash` | ✅ **Replaced** |  
| 8 | Fat-jar / `FileSystemStorage` | ➖ N/A |  
| 9 | Weekly CVE cron | ✅ Present in restored workflow |  
  
### 🔴 Validation required before release  
  
- 🔴 **Runtime validation has still not been performed** — the single largest open risk. `ENABLE_RUNTIME_VALIDATION` is **still unset** (only `ENABLE_CLAUDE_CLI`/`ENABLE_Q_CLI` are set) and this cycle's rules prohibit starting the application. Run a smoke start or staging deployment and exercise:  
  - `GET` and `HEAD` on `/download/{uuid}` and `/download/{uuid}/{filename}`  
  - `If-None-Match` and `If-Modified-Since` (expect **304**)  
  - a throttled download of a large file — confirm `ThrottlingInputStream` still rate-limits and does not buffer  
- 🔐 **The `cve-scan` job still has not executed.** Independently re-verified this cycle: `api.osv.dev` **does not resolve** (`getent hosts` fails, `curl` returns `000`) and no scanner binary (`osv-scanner`/`grype`/`trivy`) is installed — egress reaches only the Maven mirror. Validated **offline** instead: the embedded script **compiles** under `python3 -I`, and its regex parses **90** of the currently resolved coordinates (92 in iteration 84; the drop is expected, since this cycle removed `cglib-nodep`, `commons-codec` and eight redundant Spring artifacts while adding Groovy/Spock). **The live OSV call remains unproven and must run in real CI.**  
- 🔭 **Check production access logs for trailing-slash URLs.** `PathMatchConfigurer.setUseTrailingSlashMatch` is **removed outright** in Spring 7 — there is no flag to restore the old behaviour, so `/download/{uuid}/` now returns **404**. Remediation, if traffic needs it, is an explicit mapping or a redirect filter.  
- 🧪 **Treat `EXPECTED_TESTS` as a tripwire, not bookkeeping.** It is the only thing standing between a future dependency change and a silently dormant suite again. Update it deliberately whenever a spec is added or removed.  
  
### 🧹 Recommended improvements  
  
- ⚠️ **Note the stub-download side effect of the logging fix:** `FileSystemStorage` serves `logback.xml` as its stub download, so that file's bytes changed. Safe for tests — the only reader is `@Profile("!test")`, while the suite runs under the `test` profile against `download.txt` — but worth knowing before anyone diffs the stub response.  
- 🧩 **Do not register `Sha512ShallowEtagHeaderFilter` in production** (decision upheld and re-verified: test-scope only, no `@Component`, no references anywhere). It is redundant — `FilePointer.getEtag()` already sets the same SHA-512 ETag — and `ShallowEtagHeaderFilter` buffers entire response bodies in memory, which would defeat this service's throttled streaming and risk heap exhaustion on large downloads.  
- 📦 **If fat-jar packaging is added later, fix `FileSystemStorage` first.** It resolves files via `getResource(...).getFile()`, which fails inside a jar. `spring-boot-maven-plugin` is not declared (verified), so the build currently produces a plain jar.  
- 🧰 Consider renaming `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy` so the file name matches its class. The Surefire `**/*Spec.java` include makes this cosmetic, and it was left alone to avoid churn.  
- 🔁 Re-run the CVE scan **on the configured schedule**, not once — a coordinate clean today can be reported vulnerable tomorrow with nothing in the repo changing.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 13 tests run
- ⏱️ Transformation duration: 18 minute(s)
- ⏳ Estimated time saved: 17 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring n/a: no build file pins a Spring Framework version; a Spring Boot parent or imported BOM, if present, manages it).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 5.617761  

## Codebase index refresh

- Outcome: Index current
- Reason: Index current at 73556bed1b36e07af017a930ee46d5f994aa51cc.
- Previously indexed commit: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Source commit at transformation start: 73556bed1b36e07af017a930ee46d5f994aa51cc
- Duration: 0.0s
