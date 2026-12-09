# 📊 Executive Report: Java 17 Upgrade, `download-server` (Iteration 2)  
  
## 🧭 Executive Summary  
- 🎯 **Goal:** move the Spring Boot `download-server` (file download REST service) from Java 8 to **Java 17**.  
- 🤖 **How:** OpenRewrite ran `com.amazonaws.java.migrate.UpgradeToJava17` (BUILD SUCCESS in 33.9 s). Claude CLI then reconciled the dependencies and fixed the build.  
- ⚠️ **Spring track:** the automated Spring upgrade was **skipped** (`springBootTargetVersion=none`). The OpenRewrite data tables (`SourcesFileResults`) contain **no Spring recipe**.  
- 🛠️ **Spring outcome:** leaving the app on Spring 4.1.6 / Boot 1.2.3 would fail at runtime on Java 17 bytecode. Claude CLI therefore upgraded it to **Spring Boot 2.7.18 / Spring Framework 5.3.39 (javax kept)**. `mvn dependency:list` confirmed that every `org.springframework` artifact resolves to 5.3.39.  
- 🔎 **Verification gap:** the toolkit printed **no** `Verified: effective Spring Framework version...` line and **no** `WARNING: ...still < 5.3` line. The ≥ 5.3 result rests only on the Claude CLI dependency check. Post-verification is still `not_started` (`progress.json`).  
- ✅ **Result:** `mvn clean verify` on JDK 17 (Corretto 17.0.21.1) shows **BUILD SUCCESS with zero compilation errors**.  
- 🧪 **Caveat:** **no tests ran** before or after the upgrade. The test inventory shows `{"files":0,"tests":[]}`, and the one Spock spec is never compiled.  
  
## 🏗️ Application Changes  
- ☕ **Java level:** `source/target 1.8` → `<release>17</release>`, with `java.version=17` added (OpenRewrite).  
- 🔌 **Build plugin:** `maven-compiler-plugin` 3.0 → 3.16.0 (OpenRewrite).  
- 🌱 **Spring Boot parent:** 1.2.3.RELEASE → **2.7.18** (Claude CLI).  
- 🌿 **Spring Framework:** 4.1.6.RELEASE → **5.3.39**, pinned with `spring-framework.version` (Claude CLI).  
- 📦 **Dependency alignment:** explicit versions were removed from all Spring and Boot artifacts, so the Boot 2.7 BOM now manages them. Jackson resolves to 2.13.5 (Claude CLI).  
- 🧹 **Cleanup:** removed the standalone `cglib:cglib-nodep:3.1`, the unused `spring.version=4.1.1.RELEASE` property, and the duplicate `spring-test` declaration that Maven flagged (Claude CLI).  
- 🔐 **commons-codec:** 1.10 → 1.17.2 (OpenRewrite `UpgradeDependencyVersion`).  
- 🧷 **Namespace:** stays on **javax**, with no jakarta migration (the guardrail was respected).  
  
## 🧰 Tools Used  
- ☕ **Java SDK:** Amazon Corretto **17.0.21.1** (Maven runtime) and Apache Maven 3.9.16.  
- 🔄 **OpenRewrite:** `rewrite-maven-plugin` **6.42.0**, recipe `com.amazonaws.java.migrate.UpgradeToJava17`. Recipes that actually changed files:  
  - `UseMavenCompilerPluginReleaseConfiguration`  
  - `UpdateMavenProjectPropertyJavaVersion`  
  - `UpgradePluginVersion` (for both Java 11 and Java 17)  
  - `UpgradeDependencyVersion` (commons-codec)  
  - `PrimitiveWrapperClassConstructorToValueOf`  
- 🚫 **Spring recipe:** not run (`UpgradeSpringBoot_2_7` was skipped because no target was set).  
- 🤖 **Claude CLI:** Claude Code **2.1.335** with model **Claude Opus 5.5** (`global.anthropic.claude-opus-5-5`). It ran 12 turns in about 113 s for about $0.53 and finished without errors.  
- 📚 **Migration knowledge base:** doc 25 (Spring version targets) guided the choice of the javax Boot 2.7 line.  
  
## 💻 Code Changes  
- 📝 **`pom.xml`:** 14 lines added and 33 removed across the three changed files, mostly here. It holds all the version, plugin and dependency changes listed above.  
- 🔢 **`MainApplication.java`:** `new Integer("1234")` → `Integer.valueOf("1234")`, replacing a deprecated constructor (OpenRewrite).  
- 🏷️ **`Sha512ShallowEtagHeaderFilter.java`** (test source):  
  - ❌ **Problem:** Spring 5 removed `generateETagHeaderValue(byte[])`, so the `@Override` no longer compiled.  
  - ✅ **Fix:** ported to `generateETagHeaderValue(InputStream, boolean isWeak)`. It still produces a SHA-512 ETag (via Guava `ByteStreams`), now with the `W/` prefix when a weak ETag is requested (Claude CLI).  
- ✔️ **Other code:** `DownloadController`, `ExistingFile`, the `FileSystem*` classes and `ThrottlingInputStream` compiled unchanged against Spring 5.3.  
  
## ⏱️ Time Savings Estimate  
- 🤖 **OpenRewrite's own estimate:** **40 min** (8 recipe results × 5 min in `SourcesFileResults`).  
- 🧠 **Claude CLI work:** about **3–5 h** of manual effort. This covers diagnosing the Spring 4.1 vs Java 17 runtime incompatibility, choosing the javax-safe Boot 2.7 line, reworking the BOM and cleaning the POM, porting the ETag filter API, and checking the resolved dependency versions.  
- 📈 **Total:** about **4–6 engineer-hours saved**, against about 2.5 min of automated run time. The project is small (8 main classes and 1 POM), which caps the savings.  
  
## 🚀 Next Steps  
- 🔎 **Confirm the Spring version with the toolkit:** run the post-verification gate and confirm it reports an effective Spring Framework version ≥ 5.3. So far only Claude CLI's `dependency:list` has confirmed it.  
- ⚙️ **Set the Spring target explicitly:** set `springBootTargetVersion=2.7` in later runs so OpenRewrite's `UpgradeSpringBoot_2_7` applies, and records, the Spring upgrade.  
- 🧪 **Restore test coverage:** the Spock spec `DownloadControllerTest.groovy` (12 scenarios) has never compiled. Getting it running needs:  
  - the `gmavenplus` plugin,  
  - Spock 2.x (`2.3-groovy-3.0` or later),  
  - Groovy 3.x/4.x, because Spock 1.0 and Groovy 2.4.3 do not support Java 17.  
- 🚦 **Startup risk:** `groovy-all:2.4.3` is in **compile** scope, so Boot 2.7 may enable `GroovyTemplateAutoConfiguration`. Move it to `test` scope and run a context smoke test.  
- 🌐 **Repository:** remove the `http://repo.spring.io/milestone` repository or switch it to https. The log shows it failing (`Failed to access maven repository`).  
- 🛡️ **Dependency hygiene:** run a CVE review on Guava 18.0, commons-io 2.4 and the Boot-managed Jackson 2.13.5, then upgrade them within the javax-compatible lines.  
- 🧭 **Future path:** plan a later move to Spring Boot 3.x / jakarta (Java 21+). Boot 2.7 is past open-source support.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: test execution not recorded (see post-upgrade-verification.log)
- ⏱️ Transformation duration: 4 minute(s)
- ⏳ Estimated time saved: 10 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Claude CLI usage

💳 Estimated Claude CLI usage (USD): 1.086713  
