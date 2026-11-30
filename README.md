# Amazon Q Code Transformation: Sample Java 8 Project Built With Maven
Use this to test out Amazon Q Code Transformation!

## Java 17 upgrade notes

The project now builds with `<release>17</release>` on Spring Boot 3.2.12 (Spring Framework 6.1.21). The build and the 12 Spock specs pass on JDK 17 and JDK 25.

### Changes
- maven-compiler-plugin 3.0 -> 3.13.0, `maven.compiler.release=17`.
- Removed the plain-HTTP `repo.spring.io/milestone` repository. Maven 3.9+ blocks it, and every dependency resolves from Maven Central.
- Spring Boot 1.2.3 -> 3.2.12 (parent). Spring artifacts are now managed by the BOM. The duplicate `spring-test` declaration was removed.
- Guava 18.0 -> 33.8.0-jre, commons-io 2.4 -> 2.22.0, commons-codec 1.10 -> 1.23.0, cglib-nodep 3.1 -> 3.3.0.
- `org.codehaus.groovy:groovy-all` 2.4.3 -> `org.apache.groovy:groovy` 5.0.8. Groovy 2.4 fails under the JDK 17+ module system. Spock 1.0-groovy-2.4 -> 2.5-groovy-5.0.
- Added gmavenplus-plugin 5.1.0 (compileTests, targetBytecode 17) and a Surefire `**/*Spec.java` include. Before this change the Spock specs in `src/test/groovy` were never compiled or run (baseline: 0 tests).
- Tests: `@ContextConfiguration` -> `@SpringBootTest`. `FileExamples` now uses fixed UUIDs instead of random ones. `Sha512ShallowEtagHeaderFilter` was updated to the Spring 6 `generateETagHeaderValue(InputStream, boolean)` signature and keeps weak-ETag support.
- `logback.xml`: the unnamed nested appender became a named `CONSOLE` appender, because logback 1.5 requires appender names.
- `new Integer(String)` (deprecated for removal) -> `Integer.valueOf`.

### Deviations from mandated versions / skipped updates
| Item | Mandated / default | Chosen | Reason |
|------|-------------------|--------|--------|
| Jackson (`jackson-bom.version`) | 2.15.2 (Boot BOM: 2.15.4) | 2.18.12 | 2.15.x has HIGH CVEs (e.g. CVE-2026-91777, CVE-2026-54512), fixed in 2.18.11+ |
| Tomcat (`tomcat.version`) | 10.1.33 (BOM) | 10.1.62 | CVE remediation, latest 10.1.x |
| Logback (`logback.version`) | 1.4.14 (BOM) | 1.5.38 | CVE remediation |
| Log4j API bridge (`log4j2.version`) | 2.21.1 (BOM) | 2.25.5 | CVE-2026-49844 |
| json-smart / xmlunit2 / assertj (test) | 2.5.1 / 2.9.1 / 3.24.2 (BOM) | 2.5.2 / 2.10.4 / 3.27.7 | CVE remediation |
| Spring Framework (`spring-framework.version`) | 6.1.15 (BOM) | 6.1.21 | Latest 6.1.x patch |
| Spring Boot | 3.2.12 | 3.2.12 (kept) | Mandated version kept. **Known unremediated CVEs:** spring-webmvc 6.1.21 CVE-2026-47884 (CRITICAL, XsltView, not used here), CVE-2026-41845/41842 (HIGH); spring-core CVE-2025-41249 (HIGH); spring-expression CVE-2026-41850 (HIGH); spring-boot CVE-2025-22235 (HIGH, applies only with Spring Security); micrometer-core 1.12.13 CVE-2026-40984 (HIGH). The 6.1 / Boot 3.2 lines have no fixes. Remediating them needs Spring Boot 3.5.x (Spring 6.2.19, Micrometer 1.15.x) or later. |
| Lombok, Jakarta EE APIs (validation/servlet/persistence), DB/ORM | n/a | not applicable | The project does not use them. No `javax.*` imports exist. Spring Boot 3 brings `jakarta.annotation-api` 2.1.1 and the Servlet 6 (Tomcat 10.1) APIs transitively. |
| Gradle wrapper | 8.11+ | n/a | Maven project |
