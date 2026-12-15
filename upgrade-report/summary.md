# Java 17 Upgrade Report: download-server (Iteration 2)  
  
## 📋 Executive summary  
- ☕ `download-server` was upgraded from Java 1.8 to Java 17. OpenRewrite (`com.amazonaws.java.migrate.UpgradeToJava17`) made the build and API changes, and the Kiro CLI build-fix pass finished the Spring Boot, Spock and Groovy test changes.  
- ✅ The post-upgrade verification build succeeded, and 12 automated tests ran with 0 failures and 0 errors.  
- 🌱 Spring Boot moved from 1.2.3.RELEASE to 2.7.18, and Spring Framework is pinned to 5.3.39. The runtime validation reports: "OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3)."  
- ⚠️ The runtime smoke-start tier did not start the application: "Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)." How the application behaves at runtime is therefore unverified. The evidence covers compile, unit tests and a static Spring check only.  
- 🧪 Before the upgrade no test classes ran (code-upgrade.log: "0 test class(es) ran before the upgrade, 1 after"). The Groovy Spock spec now compiles and runs.  
- 🔑 The credential mask check ran during the Kiro CLI pass. code-upgrade.log records that `KIRO_API_KEY` was printed unmasked.  
  
## 🛠️ Application changes  
- 📦 5 files changed, with 67 insertions and 83 deletions (`git diff --stat`):  
  - `pom.xml`  
  - `src/main/java/com/nurkiewicz/download/MainApplication.java`  
  - `src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy`  
  - `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
  - `summary.md` (the iteration's working notes, committed to the branch)  
- ➕ **Added** (scope taken from the `pom.xml` diff):  
  - `org.codehaus.groovy:groovy` (version LATEST; no version in the pom, so the Spring Boot 2.7.18 BOM manages it, and the build used Groovy 3.0.19). Scope: `test`.  
  - `org.codehaus.gmavenplus:gmavenplus-plugin` (version 3.0.2). This is a build plugin that runs the `addTestSources` and `compileTests` goals. It is not packaged with the application.  
  - `org.apache.maven.plugins:maven-surefire-plugin` (version LATEST; no version in the pom, so the Boot parent manages it). This is a build plugin that adds `**/*Spec.java` to the test includes. It is not packaged with the application.  
  - 🟢 None of the added entries is a compile- or runtime-scope API, so none adds a classloader-conflict risk.  
- ➖ **Removed**:  
  - `org.springframework:spring-test` (version 4.1.6.RELEASE). It was declared twice.  
  - `cglib:cglib-nodep` (version 3.1)  
  - `org.springframework:spring-beans` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-context` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-webmvc` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-web` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-aop` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-core` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-expression` (version 4.1.6.RELEASE)  
  - `org.codehaus.groovy:groovy-all` (version 2.4.3)  
- ⬆️ **Upgraded**:  
  - `org.springframework.boot:spring-boot-starter-parent` (version 1.2.3.RELEASE -> 2.7.18)  
  - `org.springframework.boot:spring-boot-starter-web` (version 1.2.3.RELEASE -> LATEST, managed by the Boot parent)  
  - `org.springframework.boot:spring-boot-starter-actuator` (version 1.2.3.RELEASE -> LATEST, managed by the Boot parent)  
  - `org.springframework.boot:spring-boot-starter-test` (version 1.2.3.RELEASE -> LATEST, managed by the Boot parent)  
  - `org.springframework:spring-context-support` (version 4.1.6.RELEASE -> LATEST, managed by the Boot parent, which `spring-framework.version` 5.3.39 overrides)  
  - `org.spockframework:spock-spring` (version 1.0-groovy-2.4 -> 2.3-groovy-3.0)  
  - `org.spockframework:spock-core` (version 1.0-groovy-2.4 -> 2.3-groovy-3.0)  
  - `commons-codec:commons-codec` (version 1.10 -> 1.17.2)  
  - `org.apache.maven.plugins:maven-compiler-plugin` (version 3.0 -> 3.16.0)  
- ⚙️ **Properties**: added `java.version` = 17 and `spring-framework.version` = 5.3.39, and removed the unused `spring.version` = 4.1.1.RELEASE.  
  
## 🧰 Tools used  
- ☕ Java SDK 17: the verification build compiled with `javac [debug parameters release 17]`.  
- 🔄 OpenRewrite: `rewrite-maven-plugin` 6.42.0 with the recipe `com.amazonaws.java.migrate.UpgradeToJava17`. Applied sub-recipes include `UseMavenCompilerPluginReleaseConfiguration`, `UpdateMavenProjectPropertyJavaVersion`, `UpgradePluginVersion`, `UpgradeDependencyVersion` (commons-codec 1.17.x) and `PrimitiveWrapperClassConstructorToValueOf`.  
- 🤖 Amazon Kiro CLI 3.10.3 with the model `claude-opus-5.5`, which ran the automated build fix and report generation.  
- 🟦 Groovy 3.0.19 through `gmavenplus-plugin` 3.0.2 for the Spock test compilation.  
  
## 💻 Code changes  
- 🔢 `MainApplication.java` (OpenRewrite): `new Integer("1234")` -> `Integer.valueOf("1234")`.  
- 🏗️ `pom.xml` (OpenRewrite): `<source>1.8</source>`/`<target>1.8</target>` -> `<release>${java.version}</release>`.  
- 🏷️ `Sha512ShallowEtagHeaderFilter.java` (Kiro CLI): the override `generateETagHeaderValue(byte[] bytes)` -> `generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException`. It still hashes with SHA-512, now reads the stream with Guava `ByteStreams.toByteArray`, and adds a `W/` prefix when `isWeak` is true.  
- 🧪 `DownloadControllerTest.groovy` (Kiro CLI): `private static final String TEXT_FILE` -> `private static String TEXT_FILE`, with a comment that Groovy 3+ inlines a `static final String` at compile time and so froze a random UUID. The test assertions are unchanged.  
  
## ⚠️ Risks  
- 🚦 **Runtime unverified**: the smoke-start tier was skipped ("Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)."). Nothing in this iteration shows that the application starts or serves requests outside the MockMvc tests.  
- 🌱 **Major framework jump**: Spring Boot 1.2.3 -> 2.7.18 and Spring 4.1 -> 5.3 change auto-configuration, actuator endpoints and properties, and logging defaults. The single spec covers only `DownloadController` through MockMvc, so actuator and embedded-server behaviour are not tested.  
- 🏷️ **ETag filter helper**: `Sha512ShallowEtagHeaderFilter` stays in the `org.springframework.web.filter` package and overrides a protected Spring method whose signature changed in Spring 5. It now also emits weak ETags (`W/`) when Spring asks for them. Future Spring upgrades may break it again.  
- 🧪 **Test changes**: the test infrastructure moved from Spock 1.0/Groovy 2.4 to Spock 2.3/Groovy 3, and `TEXT_FILE` in the spec is no longer `final`. The assertions are unchanged, but this spec has no pre-upgrade run to compare against.  
- 🔑 **Credential exposure**: code-upgrade.log records that `KIRO_API_KEY` appeared unmasked in the environment check output.  
  
## ⏱️ Time savings  
- ⌛ Transformation duration: 9 minute(s).  
- 💰 Estimated time saved: 240 minute(s).  
  
## 🚀 Next steps  
- ▶️ Enable the smoke-start tier (`export ENABLE_RUNTIME_VALIDATION=true`), or boot the app in a test environment, to check startup, the `/download` endpoints and actuator endpoints on Java 17.  
- 🔑 Rotate `KIRO_API_KEY` and fix the masking of job-environment output.  
- 🧪 Add tests for actuator endpoints and for `Sha512ShallowEtagHeaderFilter`, which no test currently exercises.  
- 🧹 Remove or switch to https the `http://repo.spring.io/milestone/` repository, which OpenRewrite reported it could not access.  
- 📦 Review the direct dependencies this iteration did not change (for example `guava` and `commons-io`) in a follow-up.  
- 📦 Move `Sha512ShallowEtagHeaderFilter` into the project's own package.  
- 🔭 Plan a later move to Spring Boot 3.x on the jakarta namespace as a separate upgrade.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 9 minute(s)
- ⏳ Estimated time saved: 240 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 16.49  
Includes 0.71 for job setup (startup smoke test and knowledge-base indexing).  
