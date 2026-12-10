# Java 17 upgrade — download-server (iteration 6)

**Result: `mvn clean verify` passes. Zero compilation errors, 12/12 tests green.**

Target selected: **Spring Boot 2.7.18 / Spring Framework 5.3.31, javax namespace, Java 17**
(per knowledge base doc 25: Java 17 + javax → Boot 2.7 / Spring 5.3). No `javax.*` → `jakarta.*`
migration was performed, and none is correct on this track.

## Starting state

The POM was reset to its pre-upgrade state (commit `73556be` "reset pom.xml to original version"):
Boot parent 1.2.3.RELEASE, nine hand-pinned `spring-*` 4.1.6.RELEASE dependencies, only
`java.version=17` and the compiler plugin carried over. This confirms the iteration-5 carry-over
note that **every cycle restarts from Boot 1.2.3** because `springBootTargetVersion=none`; no
OpenRewrite Spring recipe ran this cycle either.

## Changes

### `pom.xml`
- Parent `spring-boot-starter-parent` 1.2.3.RELEASE → **2.7.18**.
- Removed all nine hand-pinned `spring-*` 4.1.6.RELEASE dependencies (`spring-core`, `-beans`,
  `-context`, `-context-support`, `-web`, `-webmvc`, `-aop`, `-expression`, `-test`) and the
  pinned `1.2.3.RELEASE` starter versions — versions now come from the parent BOM. Verified via
  `mvn dependency:tree`: all `spring-*` resolve uniformly to **5.3.31**, no Spring 4.x remains.
- Removed `cglib:cglib-nodep:3.1` (Spring 5 bundles repackaged CGLIB; the standalone artifact
  only creates conflicts) and the now-unused `spring.version` property.
- Removed the `http://repo.spring.io/milestone/` repository — plaintext HTTP, and nothing needs it.
- `guava` 18.0 → **32.1.3-jre**; `commons-io` 2.4 → **2.16.1**. `commons-codec` left at 1.17.2.
- Groovy/Spock moved off the dead Groovy 2.4 line: `groovy-all:2.4.3` → BOM-managed
  `org.codehaus.groovy:groovy` (**3.0.19**, test scope), `spock-core`/`spock-spring`
  `1.0-groovy-2.4` → **2.3-groovy-3.0**. Groovy 2.4 cannot compile or run on Java 17.
  Deliberately stayed on Groovy 3 (`org.codehaus.groovy`) rather than Groovy 4: Boot 2.7's BOM
  imports `org.codehaus.groovy:groovy-bom:${groovy.version}`, so overriding `groovy.version` to a
  Groovy 4 coordinate makes the BOM import unresolvable and the build unreadable.
- Added **gmavenplus-plugin 3.0.2** (`addTestSources` + `compileTests`) — see below.
- Added `maven-surefire-plugin` `<includes>` for `**/*Spec.java` alongside `**/*Test*.java`.
- Added `spring-boot-maven-plugin` so the artifact is a launchable Boot jar
  (`Start-Class: com.nurkiewicz.download.MainApplication`, 42 nested libs).
- Dropped the pinned `maven-compiler-plugin` version in favour of the parent-managed 3.10.1,
  keeping `<release>17</release>`.

### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`
The only genuine compilation error. `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])`
does not exist in Spring 5.3; verified against the actual jar with `javap`, the signature is
`generateETagHeaderValue(InputStream, boolean isWeak) throws IOException`. Adapted the override,
keeping SHA-512 hashing and the quoted-hash format, and honouring the new weak-ETag flag
(`W/` prefix). The class is unreferenced dead code but must compile.

### `src/test/java/com/nurkiewicz/download/FileExamples.java`
`TXT_FILE_UUID` / `NOT_FOUND_UUID` changed from `UUID.randomUUID()` to fixed `UUID.fromString(...)`.
This is the iteration-5 "fixed test UUIDs" item, now independently diagnosed and confirmed from
bytecode rather than inherited on trust.

### `src/main/java/com/nurkiewicz/download/FileSystemPointer.java`
`Files.hash(target, Hashing.sha512())` → `Files.asByteSource(target).hash(Hashing.sha512())`.
The Guava bump deprecates `Files.hash`, which left the build emitting a warning at
`FileSystemPointer.java:[22,41]`. Behaviour-identical, and directly covered by the
`should not send file if ETag matches content` spec, which asserts the exact SHA-512 hex of
`download.txt`. The build is now clean under `-Dmaven.compiler.showDeprecation=true`:
**zero warnings, zero deprecations**.

## The Groovy spec was never actually compiled before this cycle

Worth flagging for review: the baseline POM had **no Groovy compiler plugin and no
`src/test/groovy` source root**, so `DownloadControllerTest.groovy` was silently never compiled
or run — baseline `target/test-classes` contained only `FileExamples` and `FileStorageStub`, no
`DownloadControllerSpec`. The suite reported success while testing nothing. Adding gmavenplus
makes all 12 specs genuinely execute (each loads the full `@SpringBootApplication` context).

Once they ran, 11 of 12 failed with a uniform 404. Root cause, confirmed by decompiling the
compiled spec:

```
private static final String TEXT_FILE = "/download/8d386b9e-b446-42da-8cab-4d962b2bb27a/file.txt";
```

The Groovy compiler loads `FileExamples`, executes its static initializer **at compile time**, and
constant-folds `'/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'` into a String literal. With
`UUID.randomUUID()` the baked-in literal comes from the *compiler's* JVM and can never match the
fresh UUID generated at test runtime, so `FileStorageStub` always returned `Optional.empty()`.
Diagnosed by instrumenting the stub (single classloader, single `FileExamples` class, two different
UUID values), then proven in the constant pool. Fixing the fixture to stable UUIDs makes the
compile-time and runtime values agree. No assertion was weakened — the UUID values are arbitrary
fixtures that nothing asserts on, and all 12 specs now pass on their original assertions.

## Verification performed

- `mvn clean verify -Dmaven.compiler.showDeprecation=true` → BUILD SUCCESS, **zero warnings, zero
  deprecations**, `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`.
- Actuator surface confirmed from the test log: `Exposing 1 endpoint(s) beneath base path '/actuator'`,
  i.e. Boot 2.7's secure-by-default exposure is in effect as decided below.
- `mvn dependency:tree` → Boot 2.7.18 / Spring 5.3.31 uniform; no Spring 4.x, no `cglib-nodep`.
- Bytecode major version **61** (Java 17) confirmed via `javap -verbose`.
- Namespace guardrail: zero `jakarta.*` imports in `src/`. `jakarta.annotation-api:1.3.5` and
  `jakarta.xml.bind-api:2.3.3` appear transitively, but these are Jakarta EE 8 artifacts that still
  ship the `javax.*` *packages*; `javap` on `spring-web-5.3.31` confirms `javax.servlet.*`.
- Per instructions, the application jar was **not** executed.

## Next steps

- **Set `springBootTargetVersion=2.7` in the pipeline** — unchanged from iteration 5 and still the
  highest-value action. It is pipeline configuration, not code, so it cannot be fixed from inside the
  repository. Until it is set, every cycle restarts from Boot 1.2.3 and the Spring upgrade is carried
  entirely by the agent with no recipe and no pipeline gate asserting the effective version.
- **Set `ENABLE_RUNTIME_VALIDATION=true`** — still unset (fourth consecutive iteration), so the
  smoke-start gate never ran. The build now produces a launchable Boot jar, so the gate has
  something to start. Substitute evidence: all 12 specs load the full application context.
- **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and
  `/download/{uuid}/{filename}`, plus `/actuator/health`. Specifically confirm throttled streaming
  (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) under real Tomcat 9 rather than MockMvc.
  Not performable here.
- **Confirm the actuator surface with the service owner.** Boot 2.7 exposes only `/actuator/health`
  by default, versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`. There is
  no `application.properties`/`application.yml` in the tree and nothing references an actuator path,
  so there is no in-repo evidence of a dependent dashboard or probe. Kept Boot 2.7's secure-by-default
  exposure rather than re-opening endpoints on a guess; if something does depend on the old paths,
  re-expose explicitly via `management.endpoints.web.exposure.include`.
- **Review the `FileExamples` fixed UUIDs** — the in-file comment explains the Groovy constant-folding
  reason, which is non-obvious to a reader seeing only the diff.
- **Consider renaming `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`.** The file
  name and the class name (`DownloadControllerSpec`) disagree, which is why the surefire `<includes>`
  entry for `**/*Spec.java` is required. Left alone as out of scope for this upgrade.
- **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing, and
  flagged in its own javadoc) — replace with the real storage implementation before production use.
- **`If-Modified-Since` precision.** The spec sends RFC-1123 (whole seconds) while
  `FileSystemPointer.modifiedAfter` compares a millisecond-precision timestamp, but the 304 is produced
  earlier by Spring's own `ServletWebRequest.checkNotModified` (second precision), so the app-level
  comparison is effectively dead code on this path. Worth tidying for HTTP correctness; left alone as
  pre-existing behaviour. Relatedly, binding the header to `Optional<Date>` relies on
  `ObjectToObjectConverter` finding the deprecated `new Date(String)` constructor — fine on Java 17, but
  an explicit `@DateTimeFormat` or an `Instant`-based signature would be more robust long-term.
- **`spock-core` resolves `junit-platform-engine` to 1.8.2**, down from the 1.9.2 it declares, because
  the Boot 2.7.18 `junit-bom` wins. All 12 specs pass, so the BOM-consistent set is correct; if a future
  Spock feature misbehaves, pin `junit-jupiter.version` to 5.9.x rather than overriding individual
  `junit-platform-*` artifacts.
- **Boot 3 / jakarta is a separate iteration.** This cycle deliberately lands on the javax-terminal 2.7
  line. Do not start the jakarta move until this is merged and verified.
- **Note on the carry-over instructions:** the "Improvement recommendations" section of the iteration-5
  notes arrived truncated in this cycle's prompt. I recovered the full text from iteration 5's
  `summary.md` in git history (commit `9633e72`) and reconciled against it; the one genuine code gap it
  revealed — the Guava `Files.hash` deprecation — is fixed above, and its remaining open items are
  carried forward in this list.
