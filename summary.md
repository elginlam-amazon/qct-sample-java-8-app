# Java 17 upgrade summary

## What changed
- `pom.xml`
  - Java 17 (`<release>17</release>`, maven-compiler-plugin 3.16.0) and commons-codec 1.17.2, both from the OpenRewrite pass.
  - Spring Boot parent 1.2.3.RELEASE -> 2.7.18 (the javax line). Spring 4.1 cannot run on Java 17 class files.
  - Spring Framework pinned to 5.3.39 with the `spring-framework.version` property. All `org.springframework:*` artifacts now resolve to 5.3.39.
  - Removed the hard-coded `4.1.6.RELEASE` Spring artifacts (the Boot BOM manages them now), the duplicate `spring-test` declaration, the unused `spring.version` property and the standalone `cglib-nodep` (Spring repackages cglib).
- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`: now overrides the Spring 5.3 signature `generateETagHeaderValue(InputStream, boolean)`, because the old `byte[]` method no longer exists. It still produces a SHA-512 ETag and adds the `W/` prefix for weak ETags.
- No `javax.*` -> `jakarta.*` changes were made.

## Verification
- `mvn clean test` gives BUILD SUCCESS with zero compilation errors.
- `mvn dependency:list` shows no Spring Framework artifact below 5.3.39.

## Next steps
- The Spock spec `src/test/groovy/.../DownloadControllerTest.groovy` (class `DownloadControllerSpec`) has never been compiled or run, either before or after the upgrade. The build has no Groovy compiler plugin, and Surefire's default includes skip `*Spec`. The test count is 0 both before and after. To turn it on:
  1. Add gmavenplus-plugin.
  2. Move to `org.spockframework:spock-core`/`spock-spring` `2.3-groovy-3.0` with Groovy 3.0.x, replacing `groovy-all` 2.4.3, which does not support Java 17.
  3. Add `**/*Spec.java` to the Surefire includes.
  4. Make sure the JUnit Platform runs the specs.
- `groovy-all` 2.4.3 is on the compile scope, but no main source uses it. Consider changing it to test scope or removing it.
- Guava 18.0 and commons-io 2.4 were left unchanged because they build and work. Consider upgrading them to address CVEs.
- The `repo.spring.io/milestone` repository uses `http://`. Maven 3.8+ blocks plain-HTTP repositories, and the build does not need this repository.
