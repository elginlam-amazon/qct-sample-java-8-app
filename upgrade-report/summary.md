# Java 17 Upgrade: Executive Report (Iteration 2)  
  
## 📋 Executive summary  
- 🎯 The `download-server` Maven project was upgraded to Java 17. OpenRewrite (`com.amazonaws.java.migrate.UpgradeToJava17`) made the first pass, and the Kiro CLI build-fix pass completed the upgrade. The changes are committed to the iteration branch as `1bebc09 Upgrade to Java 17 on Iteration 2`.  
- 🌱 Spring Boot moved from 1.2.3.RELEASE to 2.7.18, which keeps the application on the `javax.*` namespace. Runtime validation reports: "OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3)."  
- ✅ The post-upgrade verification build succeeded, and 12 automated tests ran.  
- ⚠️ Runtime validation also reports: "Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)." The application was not started, so its runtime behaviour is unverified.  
  
## 🧩 Application changes  
- 📦 The branch diff touches 5 files, with 74 insertions and 104 deletions:  
  - `pom.xml`  
  - `src/main/java/com/nurkiewicz/download/MainApplication.java`  
  - `src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy`  
  - `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`  
  - `summary.md`  
- ➕ **Added** (from report.json, with scope from the `pom.xml` diff):  
  - `org.codehaus.groovy:groovy` (version LATEST): `test` scope. The version is not set in the POM, so the Spring Boot parent manages it.  
  - `org.codehaus.gmavenplus:gmavenplus-plugin` (version 3.0.2): a build plugin with no dependency scope. It runs the `addTestSources` and `compileTests` goals.  
  - `org.apache.maven.plugins:maven-surefire-plugin` (version LATEST): a build plugin with no dependency scope. The version comes from the parent. It includes `**/*Test.java` and `**/*Spec.java`.  
  - 🛡️ None of the added items is a compile- or runtime-scope API that the runtime or an application server already provides, so they add no classloader-conflict risk.  
- ➖ **Removed:**  
  - `org.springframework:spring-test` (version 4.1.6.RELEASE)  
  - `cglib:cglib-nodep` (version 3.1)  
  - `org.springframework:spring-beans` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-context` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-context-support` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-webmvc` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-web` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-aop` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-core` (version 4.1.6.RELEASE)  
  - `org.springframework:spring-expression` (version 4.1.6.RELEASE)  
  - `org.codehaus.groovy:groovy-all` (version 2.4.3)  
- ⬆️ **Upgraded:**  
  - `org.spockframework:spock-spring` (version 1.0-groovy-2.4 -> ${spock.version})  
  - `commons-io:commons-io` (version 2.4 -> 2.18.0)  
  - `commons-codec:commons-codec` (version 1.10 -> 1.17.2)  
  - `org.springframework.boot:spring-boot-starter-web` (version 1.2.3.RELEASE -> LATEST)  
  - `org.springframework.boot:spring-boot-starter-actuator` (version 1.2.3.RELEASE -> LATEST)  
  - `org.springframework.boot:spring-boot-starter-test` (version 1.2.3.RELEASE -> LATEST)  
  - `org.spockframework:spock-core` (version 1.0-groovy-2.4 -> ${spock.version})  
  - `com.google.guava:guava` (version 18.0 -> 33.4.0-jre)  
  - `org.springframework.boot:spring-boot-starter-parent` (version 1.2.3.RELEASE -> 2.7.18)  
  - `org.apache.maven.plugins:maven-compiler-plugin` (version 3.0 -> 3.16.0)  
- 🔖 In the `pom.xml` diff, `${spock.version}` is set to `2.3-groovy-3.0`. The starters marked LATEST have no version in the POM, so the 2.7.18 parent manages them.  
  
## 🛠️ Tools used  
- ☕ **Java SDK:** Java 17. The compiler plugin targets `<release>${java.version}</release>`, with `java.version` set to 17.  
- 🔧 **OpenRewrite:** `rewrite-maven-plugin` 6.42.0, running the recipe `com.amazonaws.java.migrate.UpgradeToJava17`. code-upgrade.log shows it changed:  
  - `pom.xml`, through `UseMavenCompilerPluginReleaseConfiguration`, `UpdateMavenProjectPropertyJavaVersion`, `UpgradePluginVersion`, and `UpgradeDependencyVersion` for commons-codec.  
  - `MainApplication.java`, through `PrimitiveWrapperClassConstructorToValueOf`.  
- 🤖 **Amazon Kiro CLI:** version 2.35.1 with the model `claude-opus-5.5`. The log records "succeeded on model: claude-opus-5.5 after 1 attempt(s)".  
  
## 💻 Code changes  
- 🔢 `src/main/java/com/nurkiewicz/download/MainApplication.java`: `new Integer("1234")` -> `Integer.valueOf("1234")`.  
- 🔐 `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`:  
  - Before, the class overrode `generateETagHeaderValue(byte[])`. That method no longer exists in Spring 5, so the class would not compile.  
  - It now overrides `generateETagHeaderValue(InputStream, boolean)`. It reads the stream with `StreamUtils.copyToByteArray`, still hashes with SHA-512, and adds the `W/` prefix when the ETag is weak.  
- 🧪 `src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy`:  
  - `private static final String TEXT_FILE` -> `private static String TEXT_FILE`, with the comment "not final: Groovy would otherwise inline the random UUID at compile time".  
  - No assertions changed.  
- 🏗️ `pom.xml`:  
  - Moved the parent to 2.7.18.  
  - Added the `java.version` (17), `spring-framework.version` (5.3.39) and `spock.version` properties, and removed `spring.version`.  
  - Replaced compiler `source`/`target` 1.8 with `release`.  
  - Added the gmavenplus and surefire plugin configuration.  
  - Removed the `http://repo.spring.io/milestone/` repository.  
  - Removed the starter version literals and changed the dependency set as listed above.  
- 📝 `summary.md`: new in-repo upgrade notes.  
  
## ⚠️ Risks  
- 🚫 The smoke-start tier was skipped, as runtime-validation.log states: "Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check)." Boot-time behaviour on Java 17 is unverified.  
- 🌱 The static Spring check passed: "OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3)." That check covers Spring version compatibility only. It does not cover runtime configuration.  
- 🔄 Moving Spring Boot from 1.2.3 to 2.7.18 spans several major versions. Defaults for actuator endpoints and security, along with some property keys, changed in Boot 2.x. The 12 tests cover the download controller, not actuator or configuration behaviour.  
- 📚 Guava jumped from 18.0 to 33.4.0-jre and commons-io from 2.4 to 2.18.0. Both build and the tests pass, but code paths the tests don't reach could still behave differently.  
- 🧪 Before this upgrade, the Spock specs were not compiled or run. Only the new gmavenplus and surefire configuration makes them run. They are new as a quality gate and have no history of passing on the old build to compare against.  
- 📦 `groovy-all` 2.4.3 used to be a compile-scope dependency and is no longer on the application's runtime classpath. Any production code that relied on Groovy at runtime would break. The main-source files in the diff are Java.  
- 🗂️ The plain-HTTP Spring milestone repository was removed. code-upgrade.log already showed "Failed to access maven repository http://repo.spring.io/milestone/", and the verification build succeeded without it.  
  
## ⏱️ Time savings  
- ⌛ Transformation duration: 8 minute(s).  
- 💰 Estimated time saved: 300 minute(s).  
  
## 🚀 Next steps  
- ▶️ Enable the advisory boot check with `export ENABLE_RUNTIME_VALIDATION=true` and re-run it to confirm the application starts on Java 17.  
- 🔍 Manually check the actuator endpoints and the `/download/{uuid}/{filename}` endpoint in a dev environment against Boot 2.7 defaults.  
- 🧹 Rename `DownloadControllerTest.groovy` to match the class it declares, `DownloadControllerSpec`.  
- 🧪 Consider moving the spec from `@ContextConfiguration` + `@WebAppConfiguration` to `@SpringBootTest` + `@AutoConfigureMockMvc`.  
- 🔭 Plan a separate iteration for Spring Boot 3.x. That step requires the `javax` -> `jakarta` migration.

## Verification results

Copied from this iteration's report.json, progress.json and runtime-validation.log after the final build. This section is not written by the AI.

- 🛠️ Post-upgrade verification build: SUCCESS
- 🧪 Automated tests: 12 tests run
- ⏱️ Transformation duration: 8 minute(s)
- ⏳ Estimated time saved: 300 minute(s)
- 🚦 Runtime validation (runtime-validation.log):
  - OK (static): no Java-17-incompatible Spring detected (effective Spring 5.3).
  - Smoke-start tier skipped (opt-in: export ENABLE_RUNTIME_VALIDATION=true to enable an advisory app-boot check).

## Kiro credit usage

💳 Kiro CLI credits used: 17.85  
Includes 1.17 for job setup (startup smoke test and knowledge-base indexing).  
