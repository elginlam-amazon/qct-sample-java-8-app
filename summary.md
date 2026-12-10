# Java 17 Upgrade — download-server

Target: **Java 17 on the javax namespace** → Spring Boot 2.7.18 / Spring Framework 5.3.31
(per knowledge-base doc 25: Java 17 is the only target with a javax-preserving Spring option).
No `javax.*` → `jakarta.*` migration was performed, and none is required.

Final state: `mvn clean verify` succeeds with **zero compilation errors** and **12/12 tests passing**.

## Starting point

The OpenRewrite pass had set `java.version=17`, bumped the compiler plugin to `release 17`,
and replaced `new Integer("1234")` with `Integer.valueOf("1234")`. It left the Spring stack
untouched: parent `spring-boot-starter-parent:1.2.3.RELEASE` with ~10 hand-pinned
`spring-*:4.1.6.RELEASE` dependencies.

The build appeared green at that point, but it was a **hollow green**:

- There was no Groovy compiler plugin, so `DownloadControllerTest.groovy` (the only test in the
  project, 12 feature methods) was **never compiled and never run**. Surefire reported no tests.
- Spring 4.1 / Boot 1.2.x cannot do runtime bytecode generation against Java 17 class files, so
  the application would have compiled but failed at startup.

## Changes

### `pom.xml`

| Change | Reason |
| --- | --- |
| Parent `1.2.3.RELEASE` → `2.7.18` | Last Boot line supporting Java 17 while staying on javax |
| Removed all 10 hand-pinned `spring-*` deps (incl. a duplicate `spring-test`) | Starters supply mutually consistent 5.3.31; stale pins are the classic mixed-classpath `NoSuchMethodError` source |
| Dropped `<version>` from the starters | Inherit managed versions from the parent |
| Removed `cglib:cglib-nodep:3.1` | Spring has bundled repackaged cglib since 3.2; standalone artifact only conflicts |
| `groovy-all:2.4.3` → `org.codehaus.groovy:groovy` (managed 3.0.19), scope `test` | Groovy 2.4 cannot run on Java 17; modular artifact aligns with the parent's `groovy.version`. Groovy is used only by tests |
| Spock `1.0-groovy-2.4` → `2.3-groovy-3.0` via a single `spock.version` property | Spock 1.0 cannot run on Java 17; one property keeps `spock-core` and `spock-spring` from drifting |
| Added `junit-jupiter.version=5.9.3` | Boot 2.7 imports junit-bom 5.8.2 → Platform 1.8.2, which would downgrade below the Platform 1.9.x that Spock 2.3 needs. Now resolves to Platform 1.9.3 |
| Added `gmavenplus-plugin:3.0.2` (`compileTests`) | Nothing compiled `src/test/groovy` before |
| Added surefire `<includes>` for `**/*Spec.java` | Class is `DownloadControllerSpec`, which matches none of surefire's default `*Test`/`*Tests` patterns — without this the suite compiles but silently does not run |
| Removed the `spring-boot-starter-test` → `spring-test` exclusion | Existed only to keep the 4.1.6 pin |
| Removed the `http://repo.spring.io/milestone/` repository | Maven 3.9 blocks plaintext-HTTP repos by default; everything needed is on Central |
| `guava 18.0` → `33.4.0-jre`, `commons-io 2.4` → `2.18.0` | KB doc 11 Java 17 floors (Guava ≥ 31, Commons IO ≥ 2.11) |

### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`

Spring 5.3 changed the extension hook from `generateETagHeaderValue(byte[])` to
`generateETagHeaderValue(InputStream, boolean isWeak)`. Adapted to the new signature, keeping the
SHA-512 ETag behaviour and now honouring the `isWeak` flag the framework passes.

### `src/test/java/com/nurkiewicz/download/FileExamples.java`

`TXT_FILE_UUID` / `NOT_FOUND_UUID` changed from `UUID.randomUUID()` to fixed literals.

This fixes a real latent defect that only became visible once the Groovy tests actually ran:
11 of 12 tests failed with 404. The Groovy compiler **constant-folds** the spec's
`private static final String TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'`.
To do so it loads `FileExamples` on the *compiler's* classpath and runs its static initializer in
the **build JVM**, then freezes the result into the class file as a `ConstantValue` attribute
(verified with `javap -v`: constant pool held a literal `/download/f53509a8-…/file.txt`, and the
class had no `putstatic` for the field). At test runtime `FileExamples` re-ran `randomUUID()` and
produced a different value, so the request URL could never match `FileStorageStub`'s expected
UUID. Fixed values make build-time and run-time agree.

The two UUIDs remain distinct, so the 404 test still exercises the not-found path. No assertion
was changed, loosened or removed, and no test was deleted, skipped or disabled.

## Verification

- `mvn clean verify` → `BUILD SUCCESS`, zero compilation errors.
- `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0` in `DownloadControllerSpec` — up from
  **0 tests actually executing** before this cycle.
- Dependency tree: Spring Framework **5.3.31** uniformly (≥ 5.3 across the module), Boot 2.7.18,
  no residual 4.x, no `groovy-all`, no `cglib`.
- javax guardrail confirmed by inspecting the resolved jars, not by assumption:
  `tomcat-embed-core:9.0.83` ships `javax/servlet`, `jakarta.annotation-api:1.3.5` ships
  `javax/annotation`, `jakarta.xml.bind-api:2.3.3` ships `javax/xml` (all Jakarta EE 8 era, i.e.
  javax packages under jakarta coordinates). Zero `jakarta.` references in `src/`.

## Next steps

- **`FileSystemPointer` deprecation warning.** `com.google.common.io.Files.hash(File, HashFunction)`
  is deprecated in modern Guava and slated for removal; the replacement is
  `Files.asByteSource(target).hash(Hashing.sha512())`. Left as a warning this cycle to avoid
  touching working logic — worth doing before any further Guava bump.
- **`Sha512ShallowEtagHeaderFilter` is not wired into the application** and has no test covering
  it; it lives under `src/test/java` in a `org.springframework.web.filter` package. It now
  compiles against Spring 5.3, but its SHA-512 ETag behaviour is unverified. Consider either
  registering it as a filter with a test, or deleting it as dead code — a product decision, so it
  was left in place.
- **Application startup was not exercised.** Per the upgrade instructions the app was not run;
  verification is compile + unit tests only. Boot 1.x → 2.7 changes actuator endpoint paths and
  defaults (actuator is on the classpath and now exposes 1 endpoint under `/actuator`), so a
  smoke test of the actual HTTP endpoints is advisable.
- **`commons-codec` appears unused** in `src/`. It was kept (at 1.17.2) rather than removed, since
  confirming it is unreachable is out of scope for a build-green cycle.
- **Boot 3.x / jakarta is deliberately NOT attempted.** It would force the javax → jakarta rename
  plus Spring Security and config-property rewrites. If that is wanted, do it as a separate
  iteration on top of this green 2.7 build.
