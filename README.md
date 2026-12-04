# Amazon Q Code Transformation: Sample Java 8 Project Built With Maven
Use this to test out Amazon Q Code Transformation!

## Java 17 / Spring Boot 3 upgrade notes

The project is built for Java 17 (`maven.compiler.release=17`) on Spring Boot 3.2.12 (Spring Framework 6.1.x).

The Spock suite (`src/test/groovy`) was never compiled or run before. It now runs through `gmavenplus-plugin`, and Surefire picks up `*Spec` classes.

### Skipped / deferred updates and deviations from the mandated versions

| Item | Mandated / original | Chosen | Reason |
|------|--------------------|--------|--------|
| Spring Boot | 3.2.12 | 3.2.12 | Kept the mandated version. Its Spring Framework 6.1 line has CVEs with no 6.1 fix (e.g. CVE-2026-47884 CRITICAL in spring-webmvc, CVE-2025-41249 HIGH in spring-core). They are fixed only in Spring Framework 6.2+, which needs Spring Boot 3.5.x. That move is deferred to a later iteration. |
| Spring Framework | BOM 6.1.15 | 6.1.21 (`spring-framework.version`) | Latest 6.1 patch. Fixes CVE-2025-41234 and CVE-2025-22233. |
| Jackson | 2.15.2 | 2.18.12 (`jackson-bom.version`) | The Spring Boot BOM overrides a declared 2.15.x, and the 2.15.x line has known CVEs. 2.18.12 is CVE-clean. |
| Embedded Tomcat | BOM 10.1.x | 10.1.62 (`tomcat.version`) | CVE remediation. |
| Logback | BOM 1.4.14 | 1.5.38 (`logback.version`) | CVE remediation. `logback.xml` now uses a named appender, which logback 1.5 requires. |
| Log4j API (bridge) | BOM 2.21.1 | 2.25.5 (`log4j2.version`) | Fixes CVE-2026-49844. |
| json-smart / xmlunit / assertj (test) | BOM 2.5.1 / 2.9.1 / 3.24.2 | 2.5.2 / 2.10.4 / 3.27.7 | CVE remediation (CVE-2024-57699, CVE-2024-31573, CVE-2026-24400). |
| Micrometer | BOM 1.12.13 | 1.12.13 (unchanged) | CVE-2026-40984 (HIGH) is fixed only in 1.15.x, which belongs to the Spring Boot 3.5 line. Deferred together with the Spring Boot 3.5 move. |
| Groovy | groovy-all 2.4.3 (compile scope) | org.apache.groovy:groovy 4.0.33 (test scope) | Groovy 2.4 cannot run on Java 17+. 4.0.33 can also read JDK 25 class files when Maven runs on a newer default JDK. It is only used by tests. |
| Spock | 1.0-groovy-2.4 | 2.4-groovy-4.0 | Spock 2.4 is needed for Spring 6.1 context injection. |
| Explicit spring-* 4.1.6 deps, cglib-nodep | declared | removed | Spring Boot starters now manage these. Spring ships its own repackaged cglib. |
| Jakarta EE APIs | n/a | n/a | The source has no `javax.*` imports. Spring Boot 3 brings in the Jakarta artifacts it needs, e.g. jakarta.annotation-api 2.1.1. |
| Lombok, Hibernate/JPA, Spring Security, Swagger | n/a | n/a | Not used by this project. |
| Build flags | n/a | `-Dspotbugs.skip=true -Dcheckstyle.skip=true` | Part of the given build command. Neither plugin is configured in this POM. |
