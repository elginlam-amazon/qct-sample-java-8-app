# Java 17 upgrade — iteration 4

## Outcome

`mvn clean verify` passes with **zero compilation errors and zero Maven warnings**, and the
**12 Spock specs now actually execute and all pass** (verified stable over 4 consecutive runs).
`spring-boot:repackage` produces an executable Boot jar (`JarLauncher` + `BOOT-INF/`).

The starting state of this iteration was the *original* pre-upgrade POM (commit `73556be`
"reset pom.xml to original version") plus the OpenRewrite Java-only pass. OpenRewrite had
changed only three things: `java.version=17`, `maven-compiler-plugin` → `3.16.0` with
`<release>`, `new Integer("1234")` → `Integer.valueOf("1234")`, and a `commons-codec` bump.
The Spring stack was untouched, so the whole Boot 1.2.3 → 2.7 hop was done here.

> **The baseline build was green but hollow.** With the original POM `mvn verify` reported
> BUILD SUCCESS while compiling **zero** Groovy test classes and running **zero** tests — there
> was no Groovy compiler plugin, and the only spec class is named `DownloadControllerSpec`
> (in `DownloadControllerTest.groovy`), which matches none of Surefire's default includes.
> A green build was therefore not evidence of anything.

## Target selected: Spring Boot 2.7.18 (Spring Framework 5.3.31, **javax**)

Per knowledge-base doc 25 (`springBootTargetVersion` → Spring mapping) Java 17 has exactly one
javax-preserving option: Boot 2.7 / Spring 5.3. The **namespace guardrail was respected** — no
`javax.*` → `jakarta.*` migration was performed and no Spring Boot 3 / jakarta recipe was run.
Verified: Spring Framework resolves to **5.3.31 (≥ 5.3) across the module**, the servlet runtime
is Tomcat 9.0.83 (`javax.servlet`), and `jakarta.annotation-api:1.3.5` /
`jakarta.xml.bind-api:2.3.3` are the renamed artifacts that still ship `javax.*` classes, so no
namespace is crossed. The source tree contains no `javax.*` or `jakarta.*` imports at all.

## Changes

### `pom.xml`

- Parent `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18**.
- **Deleted all 9 hand-pinned `spring-*` 4.1.6.RELEASE dependencies** (`spring-core`, `-beans`,
  `-context`, `-context-support`, `-web`, `-webmvc`, `-aop`, `-expression`, `-test`) and the
  duplicate `spring-test` declaration that was raising a Maven *"must be unique"* model warning.
  These are supplied transitively by the starters; leaving them pinned is the classic cause of a
  mixed Spring 4/5 classpath that compiles but fails at runtime with `NoSuchMethodError`.
- Dropped `<version>` from the `spring-boot-starter-*` entries so they inherit the parent BOM.
- Dropped the `spring-test` exclusion from `spring-boot-starter-test` (it existed only to keep
  the hand-pinned 4.1.6 copy from being overridden).
- Removed `cglib:cglib-nodep:3.1` — Spring has bundled repackaged CGLIB since 3.2; the
  standalone artifact only creates conflicts.
- Removed the unused `spring.version=4.1.1.RELEASE` property (nothing referenced it).
- Removed the `http://repo.spring.io/milestone/` repository — no milestone artifacts are needed,
  and Maven 3.9 blocks plain-HTTP repositories by default.
- Added `spring-boot-maven-plugin` (repackage) — the Boot 2.x parent does not bind it
  automatically, so without it `package` produced a plain, non-runnable jar.

### Dependency hygiene (carry-over item from iteration 3, now done)

Iteration 3 recommended this "as a separate tested change"; it is applied here as a distinct,
separately verified step on top of the green Boot 2.7 build:

- **Guava 18.0 (2014) → 33.4.8-jre.** Knowledge-base doc 11 lists Guava 31.0 as the Java 17
  minimum and 33.4.0 as recommended. Required one source change: `Files.hash(File, HashFunction)`
  is deprecated for removal, so `FileSystemPointer` now uses the documented replacement
  `Files.asByteSource(target).hash(Hashing.sha512())`.
  - **Verified the ETag is byte-identical**, because it is part of the HTTP caching contract and
    no test would have caught a silent change (both sides of the ETag assertion are computed by
    the same code). The value matches the pre-upgrade Guava 18 output *and* the independent
    `sha512sum` of the fixture:
    `0a50261e…01bf2425`.
  - The other API the carry-over flagged, Guava's `Optional.transform`/`or` in
    `ExistingFile.toMediaType`, still compiles and behaves correctly on 33.4.8-jre. The
    charset-present branch is **not** covered by any spec, so it was exercised directly against
    the new jar: `text/plain` → no-charset branch, `text/plain; charset=utf-8` → `UTF-8`.
- **commons-io 2.4 → 2.19.0** (doc 11 recommends 2.18.0). Only `FileUtils.ONE_MB` is used; still
  present and unchanged.
- **Dropped `commons-codec` entirely** — confirmed never imported anywhere in `src/`, and it is
  now absent from the dependency tree even transitively.
- Build re-verified with `-Dmaven.compiler.showDeprecation=true`: **no deprecation warnings and
  zero Maven warnings** remain.
- `Sha512ShallowEtagHeaderFilter` uses the JDK's `InputStream.readAllBytes()` rather than Guava
  `ByteStreams`, dropping an import from code introduced by this iteration.

### Groovy / Spock test stack — rebuilt as a unit

Spock `1.0-groovy-2.4` cannot run on Java 17. This was not a version bump but four coupled changes:

1. Replaced the monolithic compile-scoped `org.codehaus.groovy:groovy-all:2.4.3` with the
   modular, **test-scoped** `org.codehaus.groovy:groovy`, version-managed by the Boot BOM
   (resolves to 3.0.19) so Groovy can never drift from the parent.
2. Added **`gmavenplus-plugin` 3.0.2** (`addTestSources` + `compileTests`). The old build relied
   on nothing at all to compile `src/test/groovy`, which is why no spec ever ran.
3. Declared **`maven-surefire-plugin`** (version inherited: 2.22.2, JUnit-Platform capable) with
   `**/*Spec.java` added to `<includes>`, so `DownloadControllerSpec` is actually picked up.
   Without this the Groovy tests compile and then silently do not run.
4. Hoisted Spock into a single `spock.version=2.3-groovy-3.0` property shared by `spock-core`
   and `spock-spring` so the two cannot diverge; removed the now-stale `groovy-all` exclusion.

Test count went from **0 → 12**.

### `Sha512ShallowEtagHeaderFilter` (Spring 5.3 API break)

`ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])` no longer exists in Spring 5.3; the
hook is now `generateETagHeaderValue(InputStream, boolean isWeak)`. The `@Override` therefore
failed to compile. Re-implemented against the new signature, keeping the SHA-512 behaviour and
honouring the `isWeak` flag (`W/` prefix) the way Spring's own implementation does.

### `FileExamples` — Groovy 3 compile-time constant inlining (the real bug this iteration)

After the stack was green, **11 of 12 specs failed with `expected:<200> but was:<404>`**. This
was not a flake and not a Spring issue. Diagnosis (stack trace captured from a temporary
`<clinit>` probe, since reverted):

```
at com.nurkiewicz.download.FileExamples.<clinit>(FileExamples.java)
at java.base/jdk.internal.misc.Unsafe.ensureClassInitialized(...)
at java.lang.reflect.Field.get(...)
at org.apache.groovy.ast.tools.ExpressionUtils.transformInlineConstants(ExpressionUtils.java:236)
at org.apache.groovy.ast.tools.ExpressionUtils.transformBinaryConstantExpression(...)
```

The Groovy **3** compiler constant-folds `static final` fields by *reflectively initialising the
owning class inside the compiler JVM* and baking the value into the caller's bytecode. The spec has

```groovy
private static final String TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + '/file.txt'
```

so `FileExamples.TXT_FILE_UUID = UUID.randomUUID()` was evaluated **at compile time** and frozen
into the spec as a string literal, while `FileStorageStub` compared against a *different* random
UUID generated at test runtime. The lookup missed and the controller correctly returned 404.
Groovy 2.4 did not fold this expression. Confirmed it is a single class in a single classloader
with two different values — compile-time vs runtime.

Fix: the two fixture UUIDs are now **fixed literals** instead of `UUID.randomUUID()`, so the
inlined compile-time value and the runtime value are identical. No assertion was touched, no test
was disabled, and every spec still checks exactly what it checked before; the fixture is now
deterministic, which is strictly better for a test fixture. (The alternative — dropping `final`
to defeat inlining — would have kept the fixture non-reproducible.)

### Not changed

`DownloadControllerTest.groovy` was **not modified** — no assertion was relaxed, widened or
removed, and nothing was skipped or ignored. Business logic in `src/main` is untouched apart from
OpenRewrite's `new Integer(...)` → `Integer.valueOf(...)`.

## Next steps

### Validation still outstanding

- **`ENABLE_RUNTIME_VALIDATION` was again unset** in this iteration (checked: unset), so the
  smoke-start gate did not run — for the second iteration in a row. This is a harness/toolkit
  environment variable, not a repository setting, so it cannot be fixed from inside the codebase;
  it has to be set on the next run. The build does now produce an executable Boot jar, so the
  gate has something to launch. The run instructions also explicitly prohibit launching the
  application (`java -jar`) as a verification step, so no manual start was attempted.
  Substitute evidence that the context boots: all 12 specs load the full
  `@SpringBootApplication` context including auto-configuration and actuator.
- **Test count correction:** iteration 3's notes refer to "the 16 specs". The spec file contains
  **12** feature methods and Surefire reports 12. `DownloadControllerTest.groovy` is byte-identical
  to `HEAD` (`git diff HEAD -- src/test/groovy/` is empty), so no test was lost — 16 was a
  miscount in the previous iteration's notes.
- **Manual smoke test on a deployed instance:** `GET`/`HEAD` on `/download/{uuid}` and
  `/download/{uuid}/{filename}`, plus `/actuator/health`. Confirm throttled streaming
  (`ThrottlingInputStream`, 1 MB/s via Guava `RateLimiter`) still behaves under a real Tomcat 9
  rather than MockMvc.
- **Confirm the actuator surface with the service owner.** Only `/actuator/health` is exposed now
  (Boot 2.7 default: `EndpointLinksResolver` logs *"Exposing 1 endpoint(s) beneath base path
  '/actuator'"*), versus Boot 1.2.3's root-level `/health`, `/metrics`, `/env`, `/beans`, `/dump`.
  Verify no dashboard, probe or alert depended on the old paths. If they did, expose them with
  `management.endpoints.web.exposure.include` rather than reverting anything.

### Notes and assumptions

- **`If-Modified-Since` second-vs-millisecond precision — investigated, *not* a flake.** A prior
  iteration flagged `should not return file if wasn't modified recently` as a latent flake because
  the spec sends RFC-1123 (whole seconds) while `FileSystemPointer.modifiedAfter` compares against
  a millisecond-precision file timestamp. Checked this iteration: `target/test-classes/download.txt`
  does carry a non-zero millisecond part (e.g. `.834`), so the app's own `cached()` check does
  return false — but the 304 is produced earlier, by Spring's own conditional-request handling in
  `HttpEntityMethodProcessor` / `ServletWebRequest.checkNotModified`, which truncates to whole
  seconds. The test is therefore deterministic (4/4 green runs), and the app-level comparison is
  dead code for this path. Worth tidying for HTTP correctness, but it is pre-existing behaviour and
  was deliberately left alone.
- **`spock-core` resolves `junit-platform-engine` to 1.8.2**, down from the 1.9.2 it declares,
  because the Boot 2.7.18 `junit-bom` wins. All 12 specs pass, so leaving the BOM-consistent set
  is the right call; if a future Spock feature misbehaves, pin `junit-jupiter.version` to 5.9.x
  rather than overriding individual `junit-platform-*` artifacts.
- **Dependency hygiene is now done** (Guava 33.4.8-jre, commons-io 2.19.0, `commons-codec`
  removed) — see the section above. Nothing is left outstanding on that item.
- **`FileSystemStorage` is still a stub** returning `logback.xml` for any UUID (pre-existing,
  flagged in its own javadoc) — replace with the real storage implementation before production use.
- **The spec file name does not match its class name** (`DownloadControllerTest.groovy` contains
  `DownloadControllerSpec`). This is legal Groovy and is why the Surefire `<includes>` entry is
  required. Renaming the file to `DownloadControllerSpec.groovy` would let the default includes
  work, but was left alone to avoid churn in a test file.
- **If a jakarta future is planned:** keep the staging. This module is now a clean Boot 2.7 /
  Spring 5.3 javax baseline, which is the correct launch point for a later, separately-validated
  Boot 3.x hop (`springBootTargetVersion=3.5`) that would force `javax.*` → `jakarta.*` plus the
  Spring Security and Hibernate changes. Note that hop also requires Spock ≥ 2.4 / Groovy 4.
- **Toolkit configuration for future runs:** setting `springBootTargetVersion=2.7` (instead of
  `none`) would let `UpgradeSpringBoot_2_7` perform the framework hop automatically instead of
  leaving the entire Spring upgrade to the build-fix agent, and would activate the
  *"Verified: effective Spring Framework version…"* gate so the Spring outcome is machine-checked
  rather than agent-reported. This iteration started from an un-upgraded Spring stack again.
