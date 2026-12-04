# Java 17 Upgrade Summary

## Status: COMPLETE — zero compilation errors, 12/12 tests pass

---

## Changes Made

### 1. `pom.xml` — full dependency and plugin overhaul

| Item | Before | After | Reason |
|------|--------|-------|--------|
| Spring Boot parent | 1.2.3.RELEASE | **2.7.18** | Last javax-compatible Boot; Spring 5.3.39 managed; Java 17-capable CGLIB/ASM |
| Spring Framework explicit deps | 4.1.6.RELEASE (spring-beans, spring-context, spring-web, spring-webmvc, spring-aop, spring-core, spring-expression, spring-test ×2) | **removed** | Spring Boot 2.7 BOM manages Spring 5.3.39 |
| cglib-nodep | 3.1 | **removed** | Spring 5.3 embeds CGLIB in spring-core; standalone jar causes conflicts |
| Groovy | groovy-all 2.4.3 (compile) | **groovy 3.0.21 (test)** | Groovy 2.4 is not Java 17-compatible; 3.0.x is the last Groovy 3 release |
| Spock | 1.0-groovy-2.4 | **2.3-groovy-3.0** | Spock 1.x is not Java 17-compatible; 2.x uses JUnit 5 Platform |
| spock-spring | 1.0-groovy-2.4 | **2.3-groovy-3.0** | Aligned with spock-core |
| Guava | 18.0 | **32.1.3-jre** | Java 17 module compatibility |
| commons-io | 2.4 | **2.15.1** | Java 17 compatibility; used by updated ETag filter |
| Groovy compiler plugin | none | **gmavenplus-plugin 3.0.2** | Required to compile `src/test/groovy` sources |
| Surefire | 2.17 | **3.2.5** | 3.x required for JUnit 5 Platform (Spock 2.x) test discovery |
| junit-platform-launcher | absent | **added (test, BOM-managed)** | Surefire 3.x needs this explicitly for JUnit Platform test discovery |
| Spring milestone repo | http://repo.spring.io/milestone/ | **removed** | Spring Boot 2.7.18 is in Maven Central |
| Duplicate spring-test declaration | present | **removed** | Pom model validation warning; Boot BOM manages spring-test |

### 2. `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`

Updated override signature for Spring 5.x API change:

```java
// Spring 4.x (old — no longer exists in Spring 5.x):
protected String generateETagHeaderValue(byte[] bytes)

// Spring 5.x (new):
protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException
```

New implementation reads the stream via `IOUtils.toByteArray()` (commons-io, already a dependency) then computes SHA-512 using Guava `Hashing.sha512()`.

### 3. `src/test/java/com/nurkiewicz/download/FileExamples.java`

Changed `UUID.randomUUID()` to fixed deterministic UUIDs:

```java
// Before:
public static final UUID TXT_FILE_UUID = UUID.randomUUID();
public static final UUID NOT_FOUND_UUID = UUID.randomUUID();

// After:
public static final UUID TXT_FILE_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");
public static final UUID NOT_FOUND_UUID = UUID.fromString("22222222-2222-2222-2222-222222222222");
```

**Root cause:** Spring Boot 2.7's `SpringBootContextLoader` creates the application context via `SpringApplication.run()`, which initializes the application's class loader independently of the Groovy test spec's class loader. Under this isolation, `FileExamples` is initialized twice — once by the spec (UUID_A) and once by the Spring context loading `FileStorageStub` (UUID_B). Since `UUID.randomUUID()` produces different values each time the class is initialized, the UUID comparison `uuid.equals(TXT_FILE_UUID)` in `FileStorageStub` always failed, causing all file-serving tests to return 404. Using fixed UUIDs eliminates this sensitivity.

---

## Build Verification

```
mvn clean test
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

All 12 Spock features in `DownloadControllerSpec` pass on Java 17 + Spring Boot 2.7.18.

---

## Key Decisions

- **javax namespace preserved**: Spring Boot 2.7 is the last javax-compatible Boot version for Java 17. No jakarta migration was performed.
- **Spring Boot 2.7.18**: The last 2.7.x patch release. All Spring Framework artifacts (5.3.39) are managed by the BOM.
- **Groovy 3.0.21 / Spock 2.3-groovy-3.0**: The Groovy 3.0.x line is the minimum for Java 17 and compatible with Spock 2.3 (JUnit 5 Platform engine).

---

## Next Steps

None outstanding. The project compiles cleanly and all tests pass on Java 17 + Spring Boot 2.7.18 (javax track).
