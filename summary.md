# Java 17 upgrade summary

## Result
- `mvn clean verify` on JDK 17: **BUILD SUCCESS, zero compilation errors**.
- Effective stack: Spring Boot 2.7.18, Spring Framework 5.3.39 (all modules), Jackson 2.13.5 (Boot-managed), javax namespace retained (no jakarta migration).

## Changes
- `pom.xml`
  - Java 17 via `maven-compiler-plugin` 3.16.0 `<release>17</release>` (from OpenRewrite).
  - Parent `spring-boot-starter-parent` 1.2.3.RELEASE -> 2.7.18 (javax-terminal Boot line). Spring 4.1.6's ASM cannot read Java 17 class files, so the Java-only flip would have failed at startup.
  - `spring-framework.version` pinned to 5.3.39; explicit Spring/Boot artifact versions removed so the Boot BOM aligns everything.
  - Removed the unused `spring.version` (4.1.1.RELEASE) property, the standalone `cglib:cglib-nodep` dependency (Spring core ships repackaged CGLIB), and the duplicate `spring-test` declaration.
  - `commons-codec` 1.10 -> 1.17.2 (from OpenRewrite).
- `MainApplication.java`: `new Integer(String)` -> `Integer.valueOf(String)` (from OpenRewrite).
- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`: Spring 5 replaced `generateETagHeaderValue(byte[])` with `generateETagHeaderValue(InputStream, boolean isWeak)`. The override was ported to the new signature and still produces a SHA-512 ETag, now with the `W/` prefix when a weak ETag is requested.

## Next steps
- The Spock spec `src/test/groovy/.../DownloadControllerTest.groovy` was **never compiled or run, even before the upgrade**: the POM has no Groovy compiler plugin such as gmavenplus. Running it on Java 17 would need gmavenplus, plus Spock 2.x (`spock-core`/`spock-spring` `2.3-groovy-3.0` or later) and Groovy 3.x/4.x. Spock 1.0 / Groovy 2.4.3 do not support Java 17. That is a test-framework upgrade and was left for review.
- `org.codehaus.groovy:groovy-all:2.4.3` is declared in **compile** scope although only tests use it. With Boot 2.7, its presence can activate `GroovyTemplateAutoConfiguration`, and Groovy 2.4.3 is not Java 17 compatible. Recommend moving it to test scope (and upgrading it together with Spock), or excluding that auto-configuration. Startup was not run in this cycle, per the instructions.
- Guava 18.0 and commons-io 2.4 work on Java 17 but are very old. Consider upgrading after a CVE review. They were left unchanged to keep the change minimal.
- The `repo.spring.io/milestone` repository uses plain `http://`, which Maven 3.8+ blocks. It is not needed for the current dependency set; consider removing it or switching to https.
