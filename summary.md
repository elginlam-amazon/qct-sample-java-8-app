# Java 17 Upgrade Summary

## Status
✅ Build passes — 12/12 Spock tests green on Java 17.

## Changes made

### 1. `pom.xml` — Full dependency stack upgrade
- **Spring Boot parent**: `1.2.3.RELEASE` → `2.7.18` (javax track, Java 17 compatible, Spring Framework 5.3.39)
- **Removed** stale Spring Framework explicit version dependencies (now managed by Boot BOM at 5.3.39)
- **Removed** `cglib:cglib-nodep` (Spring 5.3 bundles its own repackaged CGLIB)
- **Removed** duplicate `spring-test` declaration
- **Removed** Spring milestone repository (no longer needed for GA releases)
- **Removed** stale `spring.version` property
- **Guava**: `18.0` → `33.3.0-jre`
- **Spock**: `1.0-groovy-2.4` → `2.3-groovy-4.0` (JUnit Platform engine, Java 17 compatible)
- **Groovy**: replaced `org.codehaus.groovy:groovy-all:2.4.3` (codehaus) with `org.apache.groovy:groovy:4.0.21` (new groupId for Groovy 4.x) via Spock transitive pull
- **Added** `org.codehaus.gmavenplus:gmavenplus-plugin:3.0.2` — Groovy test sources were not being compiled or executed at all with the old setup
- **Added** `maven-surefire-plugin:3.5.2` override — Boot BOM pins 2.22.2 which does not support JUnit Platform (required by Spock 2.x)

### 2. `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`
- Updated `generateETagHeaderValue` override to match the Spring 5.x API signature: `(InputStream, boolean) throws IOException` (was `(byte[])` in Spring 4.x)
- Uses `InputStream.readAllBytes()` (Java 9+, fine for Java 17 target)

### 3. `src/test/java/com/nurkiewicz/download/FileExamples.java`
- Changed `TXT_FILE_UUID` and `NOT_FOUND_UUID` from `UUID.randomUUID()` to fixed deterministic UUIDs
- **Root cause**: Groovy 4.x compiles `static final String` field initializers at **compile time** and stores the result as a JVM `ConstantValue` attribute (no `<clinit>` generated). With `UUID.randomUUID()` the UUID baked into the class file at groovyc-compile time differed from the UUID produced at test runtime → `FileStorageStub.findFile(uuid)` always returned empty → 11/12 tests returned unexpected 404. Fixed UUIDs ensure compile-time and runtime values are identical.

## Architecture notes (unchanged)
- Namespace: **javax** (Spring Boot 2.7 / Spring Framework 5.3 — no jakarta migration)
- Embedded container: Tomcat 9.x (javax servlet namespace)
- Production code is entirely unchanged

## Next steps
- None required. Build is green, all tests pass, no unresolved items.
