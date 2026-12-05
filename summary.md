# Java 17 Upgrade Summary — download-server

Target: Java 17 on the **javax** namespace (Spring Boot 2.7 / Spring Framework 5.3).
Result: `mvn clean verify` succeeds — **0 compilation errors, 0 warnings, 12/12 tests passing**.

## Namespace guardrail

The selected target is the javax-terminal line, so no `javax.*` → `jakarta.*` migration was
performed and no Spring Boot 3 / jakarta recipe was run. The source tree contains no `javax.*`
or `jakarta.*` imports at all. The resolved tree stays on Spring Framework 5.3.31 with the
Jakarta EE 8 artifacts Boot 2.7 ships (`jakarta.annotation-api:1.3.5`,
`jakarta.xml.bind-api:2.3.3`), which still expose the `javax.*` packages.

## Changes

### `pom.xml`

- `spring-boot-starter-parent` 1.2.3.RELEASE → **2.7.18** (last line supporting Java 17 on javax).
- Removed all nine explicitly pinned `org.springframework:*` 4.1.6.RELEASE dependencies
  (`spring-core`, `-beans`, `-context`, `-context-support`, `-web`, `-webmvc`, `-aop`,
  `-expression`, `-test`). The starters supply these transitively; leaving 4.x pins would have
  produced a mixed-version classpath that compiles but fails at runtime with `NoSuchMethodError`.
- Removed `cglib:cglib-nodep` — Spring has repackaged cglib inside `spring-core` since 3.2.
- Dropped the `<version>` from every `spring-boot-starter-*` entry and from
  `maven-compiler-plugin` so the parent BOM owns the versions.
- Removed the `spring-test` exclusion from `spring-boot-starter-test` so spring-test now comes
  from the BOM at a version matching the framework.
- Removed the unused `spring.version` property and the `http://repo.spring.io/milestone/`
  repository (plain-HTTP repositories are blocked by Maven 3.8+ and nothing needed it).
- `maven-compiler-plugin`: `source/target 1.8` → `<release>${java.version}</release>` with
  `java.version=17`.
- `commons-io` 2.4 → 2.14.0; `commons-codec` version removed (now BOM-managed).

### Test stack: Spock 1.0 / Groovy 2.4 → Spock 2.3 / Groovy 4.0

Groovy 2.4 cannot read or emit Java 17 bytecode, so the whole test stack moved as one unit:

- `spock-core` and `spock-spring` 1.0-groovy-2.4 → **2.3-groovy-4.0**.
- Replaced the `org.codehaus.groovy:groovy-all` 2.4.3 aggregate (POM-only in Groovy 4) with
  `org.apache.groovy:groovy` 4.0.24, test scope. The matching classifier/version pair is what
  Spock requires.
- Added **gmavenplus-plugin** 3.0.2 (`addTestSources`, `compileTests`). Spock 1.x relied on an
  implicit Groovy compiler; without this plugin the `.groovy` specs are silently skipped and the
  build would have reported "tests passed" having compiled none.
- The Groovy version property is named `groovy4.version`, **not** `groovy.version`: Boot 2.7's
  BOM uses `groovy.version` to import `org.codehaus.groovy:groovy-bom`, and overriding it to a
  Groovy 4 version makes that import unresolvable (Groovy 4 moved to `org.apache.groovy`).
- Declared `maven-surefire-plugin` includes covering `**/*Spec.java` / `**/*Specification.java`.
  Spock 2 runs on the JUnit Platform (the JUnit 4 runner is gone), and the only spec lives in
  `DownloadControllerTest.groovy` but declares `class DownloadControllerSpec`, so the compiled
  `DownloadControllerSpec.class` did not match Surefire's default `*Test` patterns.
  **These 12 tests therefore never executed before this upgrade.**

### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`

Spring 5 changed the `ShallowEtagHeaderFilter` extension point from
`generateETagHeaderValue(byte[])` to `generateETagHeaderValue(InputStream, boolean isWeak)`.
Updated the override to the new signature, keeping the SHA-512 digest behaviour and honouring
the new `isWeak` flag (`W/"…"`).

### `src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy`

One-token change: `FileExamples.TXT_FILE_UUID` → `FileExamples.TXT_FILE_UUID.toString()`.

Groovy 4's compiler constant-folds initialisers built from `public static final` fields: it read
`TXT_FILE_UUID` reflectively **at compile time** and baked that build-time `UUID.randomUUID()`
value into `DownloadControllerSpec.class` as a string literal (confirmed with `javap`). At
runtime the controller then received a UUID that could never match the freshly generated
`TXT_FILE_UUID`, so 11 of 12 tests returned 404. Making the expression a method call takes it
off the folding path. No assertion was relaxed and no test was skipped or removed; all 12
specs still assert exactly what they asserted before.

### `src/main/java/com/nurkiewicz/download/MainApplication.java`

`new Integer("1234")` → `Integer.valueOf("1234")` (applied by the preceding OpenRewrite pass;
retained).

## Verification

```
mvn -B clean verify
→ Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
→ BUILD SUCCESS (no warnings)
```

The application was not launched; verification is compile + unit tests, per policy.

## Next steps

Non-blocking items for a later cycle — none of these affect the green build:

1. **Guava is still 18.0 (2014).** It compiles and runs fine on Java 17 and every API in use
   (`MoreObjects`, `Hashing`, `RateLimiter`, `MediaType`, `Files.hash`) is unchanged in current
   releases, so it was left alone rather than bumped gratuitously. It does carry known CVEs
   (CVE-2018-10237, CVE-2020-8908, CVE-2023-2976); a bump to a current `-jre` release is
   recommended but is a security/dependency task, not an upgrade blocker.
2. **`Sha512ShallowEtagHeaderFilter` is dead code.** It sits in a test source tree, inside the
   `org.springframework.web.filter` package so it can reach a protected hook, and nothing
   references it. Either wire it into the application as a real filter or delete it; as it
   stands it is a maintenance trap that will break again on the next Spring major.
3. **`DownloadControllerTest.groovy` declares `DownloadControllerSpec`.** Renaming the file to
   match the class would let the spec be found by convention and make the explicit Surefire
   `includes` block unnecessary. Left alone to keep this cycle's diff minimal.
4. **The Groovy constant-folding trap is latent elsewhere.** Any future Groovy code that builds
   a `static final` value from another class's `static final` field will be folded at compile
   time. Consider making `FileExamples.TXT_FILE_UUID` / `NOT_FOUND_UUID` non-`final`, or
   deriving them deterministically, so the hazard cannot recur.
5. **`logback.xml` nests an unnamed `<appender>` directly inside `<root>`.** Logback 1.2
   (Boot 2.7) still accepts this, but it is not the documented form; switching to a named
   appender plus `<appender-ref>` would be more future-proof. It also sets the root level to
   `DEBUG`, which is noisy for a production default.
6. **No `spring-boot-maven-plugin`.** The build produces a plain jar, not an executable
   fat jar — unchanged from before the upgrade. Add the plugin if executable packaging is wanted.
7. **Boot 3.x / jakarta is a separate iteration.** This cycle deliberately lands on the javax
   terminal line. A later hop to Boot 3.5 would additionally require the full
   `javax.*` → `jakarta.*` rename, Spring Framework 6 baselines and a Servlet 6 container.
