# Amazon Q Code Transformation: Sample Java 8 Project Built With Maven
Use this to test out Amazon Q Code Transformation!

## Java 17 upgrade notes

The project targets Java 17 (`maven.compiler.release=17`) on Spring Boot 3.2.12.

### Deviations from the mandated versions, and updates that were skipped or deferred

| Item | Mandated / default | Chosen | Reason |
|------|--------------------|--------|--------|
| Jackson (`jackson-bom.version`) | 2.15.2 (the Boot 3.2.12 BOM resolves 2.15.4) | 2.18.12 | Both 2.15.x versions have HIGH CVEs (for example CVE-2026-91777 and CVE-2026-54512). The fixes exist only in 2.18.x. |
| Spring Framework (`spring-framework.version`) | 6.1.15 (Boot 3.2.12 BOM) | 6.1.21 | Fixes CVE-2025-41234 and CVE-2025-22233. Some 6.1.x CVEs remain because they are fixed only in 6.2.x or later, which needs Spring Boot 3.4 or later. Examples: CVE-2026-47884 (XsltView, not used here) and CVE-2025-41249. These are deferred to keep the mandated Spring Boot 3.2.12. |
| Spring Boot | 3.2.12 | 3.2.12 (unchanged) | CVE-2025-22235 (EndpointRequest matcher, Spring Security only, not used here) has no 3.2.x fix. Deferred. |
| Micrometer | 1.12.13 (Boot 3.2.12 BOM) | 1.12.13 (unchanged) | The CVE-2026-40984 fix is only in 1.15.x, which is outside the Boot 3.2 line. Deferred. |
| Embedded Tomcat (`tomcat.version`) | 10.1.33 | 10.1.62 | Several CRITICAL and HIGH CVEs. |
| Logback (`logback.version`) | 1.4.14 | 1.5.38 | CVEs, including CVE-2025-11226. |
| Log4j API (`log4j2.version`) | 2.21.1 | 2.25.5 | CVE-2026-49844. |
| json-smart / xmlunit / assertj (test scope) | 2.5.1 / 2.9.1 / 3.24.2 | 2.5.2 / 2.10.4 / 3.27.7 | CVE fixes. |
| Groovy / Spock (test toolchain) | groovy-all 2.4.3, Spock 1.0-groovy-2.4 | org.apache.groovy:groovy 5.0.8, Spock 2.5-groovy-5.0, gmavenplus-plugin 5.1.0 | Groovy 2.4 fails reflection checks on JDK 17 and later. Groovy 5 also works when Maven runs on a newer JDK (25). The Spock specs were not compiled before. They now compile and run. |
| Lombok, Gradle wrapper, Jakarta EE APIs | n/a | n/a | Not used by this project. Spring Boot 3 brings in jakarta.* transitively, and the sources contain no javax.* imports. |
| `-Dspotbugs.skip` / `-Dcheckstyle.skip` | n/a | n/a | Build-command flags only. Neither plugin is configured in this project. |
