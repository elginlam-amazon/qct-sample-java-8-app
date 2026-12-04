# Amazon Q Code Transformation: Sample Java 8 Project Built With Maven
Use this to test out Amazon Q Code Transformation!

## Java 17 upgrade notes

The project now builds with `maven.compiler.release=17` on Spring Boot 3.2.12 (Spring Framework 6.1.21, Groovy 4.0.33, Spock 2.4-groovy-4.0).
The Spock specification suite (12 specs) is now compiled with gmavenplus-plugin and executed by Surefire. Before the upgrade it was never compiled, so the baseline ran 0 tests.

### Skipped / deferred / deviating updates

| Item | Mandated / original | Chosen | Reason |
|------|---------------------|--------|--------|
| Jackson | 2.15.2 | 2.18.12 (`jackson-bom.version`) | The Boot 3.2.12 BOM resolves 2.15.4, which has HIGH CVEs (e.g. CVE-2026-91777, CVE-2026-54512). 2.18.12 has no known CVEs. |
| Spring Framework | managed by Boot 3.2.12 (6.1.15) | 6.1.21 (`spring-framework.version`) | Newest 6.1.x patch. Fixes CVE-2025-41234 (spring-web) and CVE-2025-22233 (spring-context). |
| Spring Framework 6.1.x remaining CVEs | - | deferred | spring-webmvc/spring-core/spring-expression 6.1.x CVEs (e.g. CVE-2026-47884 XsltView, CVE-2025-41249) have no 6.1 fix. They are only fixed in 6.2.x, which needs Spring Boot 3.5.x, above the mandated 3.2.12. The app does not use XsltView, script views, JSP tags, versioned static resources or SpEL on user input. Recommended next step: Spring Boot 3.5.x. |
| Spring Boot | 3.2.12 | 3.2.12 | Mandated version kept. CVE-2025-22235 (EndpointRequest.to() matcher) only matters with Spring Security, which this app does not use. |
| Micrometer | managed by Boot 3.2.12 (1.12.13) | unchanged | CVE-2026-40984 has no 1.12.x fix. It needs the Micrometer 1.15 line (Boot 3.5.x). Deferred together with the Spring Boot 3.5.x step. |
| Embedded Tomcat | 10.1.33 (BOM) | 10.1.62 (`tomcat.version`) | Fixes CRITICAL/HIGH Tomcat CVEs. |
| Logback | 1.4.14 (BOM) | 1.5.38 (`logback.version`) | Fixes logback-core CVEs. `logback.xml` was migrated to a named appender because logback 1.5 requires it. |
| Log4j API | 2.21.1 (BOM) | 2.25.6 (`log4j2.version`) | Fixes CVE-2026-49844. |
| json-smart / assertj / xmlunit (test) | 2.5.1 / 3.24.2 / 2.9.1 | 2.5.2 / 3.27.7 / 2.10.4 | Fixes test-scope CVEs. |
| groovy-all 2.4.3 | org.codehaus.groovy:groovy-all | org.apache.groovy:groovy 4.0.33 | Groovy 2.4 does not work on JDK 17+. The coordinate moved to org.apache.groovy. |
| Explicit Spring 4.1.6 artifact versions | 4.1.6.RELEASE | managed by the Boot BOM | Keeps all Spring modules aligned on one Spring Framework version. |
| Jakarta EE / database / Spring Security / Swagger / Lombok / Gradle | - | not applicable | None of these are used by the project. There were no `javax.*` imports to migrate. |
| `http://repo.spring.io/milestone/` repository | present | removed | Maven 3.9+ blocks plain HTTP. All dependencies resolve from Maven Central. |
| Build flags `-Dspotbugs.skip` / `-Dcheckstyle.skip` | - | kept | These come from the provided build command. Neither plugin is configured in this project. |
