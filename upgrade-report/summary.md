# Java 17 Upgrade: Executive Report (Iteration 2)  
  
## 📋 Executive summary  
- 🎯 `download-server` was moved from Java 1.8 to Java 17 (`<release>17</release>`). The build stays on the `javax` namespace with Spring Boot 2.7.18 and Spring Framework 5.3.39.  
- 🔧 OpenRewrite (`com.amazonaws.java.migrate.UpgradeToJava17`) changed `pom.xml` and `MainApplication.java`. The Kiro CLI build-fix pass then moved the Spring Boot parent from 1.2.3.RELEASE to 2.7.18 and cleaned up the Spring dependencies.  
- ✅ The post-upgrade verification build succeeded. Test execution was not recorded: the Surefire step ran, but the log shows no test totals.  
- 🌱 Runtime validation found no Spring version that is incompatible with Java 17: "OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3)."  
- ⚠️ The application was never started: "Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)." Its runtime behaviour on Java 17 is unverified.  
  
## 🧩 Application changes  
- 📄 These 4 files changed on the iteration branch (38 insertions, 61 deletions):  
  - `pom.xml`  
  - `src/main/java/com/nurkiewicz/download/MainApplication.java`  
  - `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
  - `summary.md`  
- ➕ Dependencies added: none.  
- ➖ Dependencies removed:  
  - `cglib:cglib-nodep` (version 3.1)  
  - `org.springframework:spring-beans` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-context` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-webmvc` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-web` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-aop` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-core` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-expression` (version 4.1.6.RELEASE)  
- ⬆️ Dependencies upgraded:  
  - `org.springframework.boot:spring-boot-starter-parent` (version 1.2.3.RELEASE -> 2.7.18)  
  - `org.apache.maven.plugins:maven-compiler-plugin` (version 3.0 -> 3.16.0)  
  - `commons-codec:commons-codec` (version 1.10 -> 1.17.2)  
  - `org.springframework:spring-test` (version 4.1.6.RELEASE -> LATEST)  
  - `org.springframework:spring-context-support` (version 4.1.6.RELEASE -> LATEST)  
  - `org.springframework.boot:spring-boot-starter-web` (version 1.2.3.RELEASE -> LATEST)  
  - `org.springframework.boot:spring-boot-starter-actuator` (version 1.2.3.RELEASE -> LATEST)  
  - `org.springframework.boot:spring-boot-starter-test` (version 1.2.3.RELEASE -> LATEST)  
- ℹ️ "LATEST" means the explicit version was removed from `pom.xml`. The Spring Boot 2.7.18 parent now manages the version, and `spring-framework.version` is set to 5.3.39 in the POM.  
- 🧹 The second, duplicate `spring-test` declaration (which Maven warned about in `code-upgrade.log`) and the `spring.version` (4.1.1.RELEASE) property were removed.  
  
## 🛠️ Tools used  
- ☕ Java SDK: Maven compiled with `javac [debug parameters release 17]` (`post-upgrade-verification.log`).  
- 🔄 OpenRewrite: `rewrite-maven-plugin` 6.42.0 with the recipe `com.amazonaws.java.migrate.UpgradeToJava17`.  
- 🤖 Amazon Kiro CLI: `kiro-cli 3.10.2` with the model `claude-opus-5.5`, which ran the automated build-fix, the additional user prompt and the post-migration build-fix pass.  
  
## 💻 Code changes  
- ⚙️ `pom.xml`:  
  - Added `<java.version>17</java.version>` and `<spring-framework.version>5.3.39</spring-framework.version>`.  
  - Replaced `<source>1.8</source>`/`<target>1.8</target>` with `<release>${java.version}</release>`.  
  - Made the dependency changes listed above.  
- 🔢 `MainApplication.java`: `new Integer("1234")` -> `Integer.valueOf("1234")`. OpenRewrite made this change (`PrimitiveWrapperClassConstructorToValueOf`).  
- 🔐 `Sha512ShallowEtagHeaderFilter.java` (test source): the override `generateETagHeaderValue(byte[] bytes)` -> `generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException`.  
  - It still hashes the content with SHA-512, now read through `ByteStreams.toByteArray(inputStream)`.  
  - It adds a `W/` prefix when `isWeak` is true.  
- 🗂️ `summary.md`: a new upgrade-notes file.  
  
## ⚠️ Risks  
- 🚫 Runtime behaviour is unverified: "Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)." The app was not started.  
- 🧪 Test execution was not recorded. The parity check reports "0 test class(es) ran before the upgrade, 0 after".  
  - The Kiro output in `code-upgrade.log` says the Spock spec `DownloadControllerSpec` is never compiled, because the build has no Groovy compiler plugin. So the HTTP download and caching behaviour has no automated coverage.  
- 📈 The Spring Boot 1.2 -> 2.7 jump is several major versions. It brings changes to auto-configuration, actuator endpoints and property names that compilation alone cannot detect.  
- 🏷️ The ETag override in the test filter now adds a `W/` prefix for weak ETags. This changes only test-support code.  
- 🌐 OpenRewrite could not reach `http://repo.spring.io/milestone/`, which is still declared over plain HTTP in `pom.xml`.  
  
## ⏱️ Time savings  
- ⌛ Transformation duration: 4 minute(s).  
- 💰 Estimated time saved: 180 minute(s).  
  
## 🚀 Next steps  
- ▶️ Enable the smoke-start check (`export ENABLE_RUNTIME_VALIDATION=true`), or boot the app in a test environment, to confirm it starts on Java 17.  
- 🧪 Get the Spock spec running:  
  - Add a Groovy compiler plugin (for example gmavenplus).  
  - Move to a Spock/Groovy version that supports Java 17.  
  - Include `*Spec` classes in Surefire.  
  - Confirm that the test count is above zero.  
- 🔍 Review the Spring Boot 2.x configuration and actuator changes against the application's configuration and monitoring setup.  
- 🌐 Remove the `http://repo.spring.io/milestone/` repository, or switch it to HTTPS.  
- 🛡️ Review `guava` 18.0, `commons-io` 2.4 and `groovy-all` 2.4.3 for CVEs and Java 17 support.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: test execution not recorded (see post-upgrade-verification.log)
- ⏱️ Transformation duration: 4 minute(s)
- ⏳ Estimated time saved: 180 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 9.13  
Includes 0.71 for job setup (startup smoke test and knowledge-base indexing).  
