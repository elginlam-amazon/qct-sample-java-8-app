# Upgrade summary — iteration 84

Target: **Java 25**, **Spring Boot 4.0.10** (Spring Framework 7.0.11, Jakarta EE 11, Tomcat 11).

Result: `mvn clean verify` → **BUILD SUCCESS**, **Tests run: 12, Failures: 0, Errors: 0, Skipped: 0**.

## Part 1 — making the build pass

### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`

The only compilation error left by OpenRewrite. `ShallowEtagHeaderFilter.generateETagHeaderValue`
changed signature from `(byte[])` to `(InputStream, boolean isWeak) throws IOException` in Spring
Framework 5.0+, so the override no longer matched a supertype method. Ported to the new signature,
keeping the SHA-512 ETag behaviour (Guava `Hashing.sha512()` over the stream) and honouring the
`isWeak` flag with the standard `W/` prefix.

### `pom.xml` — Groovy/Spock test stack

The Spock suite was not being compiled or executed at all: there was no Groovy compiler plugin, so
`maven-compiler-plugin` silently skipped `src/test/groovy`. Three coordinated changes were needed.

- `org.codehaus.groovy:groovy-all:2.4.16` → `org.apache.groovy:groovy` (test scope, version managed
  by the Boot BOM's `groovy-bom`, resolves to 5.0.8). Groovy 2.4 cannot run on JDK 25, and
  `groovy-all` is now a POM-only aggregator. The `dependencyManagement` block pinning
  `groovy-all` 2.4.16 was removed.
- Spock `1.0-groovy-2.4` → `2.5-groovy-5.0` for both `spock-core` and `spock-spring`, via a single
  `spock.version` property so the two cannot drift. This is the Spock line built for Groovy 5 and it
  runs on the JUnit Platform 6.0.3 that the Boot 4 BOM brings in. The now-meaningless `groovy-all`
  and `junit` exclusions on those two dependencies were dropped.
- Added `gmavenplus-plugin` 5.1.0 (`addTestSources`, `compileTests`) and a surefire `**/*Spec.java`
  include — the spec class is `DownloadControllerSpec`, which matches no surefire default pattern.

### `pom.xml` — stale dependencies

- Removed `cglib:cglib-nodep:3.1` (2014). It existed only for Spock 1.x class mocking; Spock 2.x
  mocks via Byte Buddy. Referenced by no source file, and that version cannot generate proxies on a
  modern JDK.
- `commons-io` 2.4 (2012) → 2.22.0. Used for `FileUtils.ONE_MB`.
- `guava` 29.0-jre (2020) → 33.8.0-jre. Verified against the jar that every API in use still exists:
  `Files.hash(File, HashFunction)`, `Optional.transform(..)`, `Optional.or(T)`, `RateLimiter`,
  `MoreObjects`, `Hashing.sha512()`, `ByteStreams`, `common.net.MediaType`, `common.net.HttpHeaders`.
- Removed the dead `spring.version` property (`4.1.1.RELEASE`, referenced by nothing) and the unused
  `http://repo.spring.io/milestone/` repository — plaintext HTTP, and everything resolves from
  Central since Boot 4.0.10 is GA.

### Verified resolved state

`mvn dependency:list` confirms a uniform stack with no mixed or stale coordinates: Spring Framework
7.0.11 across all modules, Boot 4.0.10, Tomcat 11.0.27, JUnit 6.0.3, Groovy 5.0.8, Spock
2.5-groovy-5.0, logback 1.5.38, Jackson 3.1.8. **No Java EE `javax.*` API artifact is present** —
`jakarta.servlet-api` 6.1.0, `jakarta.annotation-api` 3.0.0, `jakarta.xml.bind-api` 4.0.5. The
application sources contain no `javax.*` imports at all.

### Namespace and BOM audit (re-verified)

**Namespace: jakarta, and it cannot be javax.** A later instruction asked to "stay on the `javax.*`
namespace". That does not apply to this project and was not acted on. The adopted target is Spring
Boot 4.0.10 → Spring Framework 7.0.11 → Jakarta EE 11, which is a jakarta-only line: Spring 6+
dropped `javax.servlet` support outright. Moving back to `javax` would mean downgrading Boot to 2.x
and undoing the Java 25 target. In practice the question is moot for the source: the application
contains **zero** `javax.*` and **zero** `jakarta.*` imports. The only namespace-bearing coordinate
anywhere is the test-scoped `jakarta.servlet-api` in the POM, required by
`Sha512ShallowEtagHeaderFilter`'s supertype.

**Every explicit version is for an artifact no BOM covers.** Audited against the effective POM's
full inherited dependency management (1776 managed entries):

| Artifact | BOM status | Version in POM |
|---|---|---|
| `org.apache.groovy:groovy` | managed | none — BOM decides (5.0.8) |
| `jakarta.servlet:jakarta.servlet-api` | managed | none — BOM decides (6.1.0) |
| `org.springframework:spring-context-support` | managed | none — BOM decides (7.0.11) |
| `com.google.guava:guava` | **not** managed | 33.8.0-jre (required) |
| `commons-io:commons-io` | **not** managed | 2.22.0 (required) |
| `org.spockframework:spock-core` / `spock-spring` | **not** managed | `${spock.version}` (required) |

Worth noting for future audits: the Boot BOM *does* contain an artifact called `guava`, but it is
`com.github.ben-manes.caffeine:guava` (the Caffeine compatibility adapter), not
`com.google.guava:guava`. Matching on `artifactId` alone gives a false "managed" result here and
would lead to wrongly deleting a version the build needs.

## Part 2 — carry-over items from iteration 83

| # | Carry-over item | Status |
|---|---|---|
| 🚦 | Opt-in smoke start / staging deployment | **Not done** — blocked, see below |
| 🔐 | CVE scan in CI against resolved coordinates | **Wired into CI**; cannot be executed here |
| 🧵 | CI check that the build reports `Tests run: 12` | **Done** (plus an in-build backstop) |
| 🔭 | Check whether client traffic relies on trailing slashes | **Partially** — code checked, traffic unavailable |
| 🧹 | Drop redundant `org.springframework:*` declarations | **Done** |
| 🧹 | Remove unused `commons-codec` and `Integer temp` | **Done** |
| 🧹 | Rename `DownloadControllerTest.groovy` | **Done** |
| 🧹 | Decide on `Sha512ShallowEtagHeaderFilter` | **Decided: do not register** |
| 📦 | Fat-jar packaging prerequisite | Not applicable — no repackaging added |

### 🧵 CI check that the suite actually runs — done

Added `.github/workflows/build.yml` (the repo had no CI configuration at all). The `build` job runs
`mvn -B clean verify` and then asserts the literal line
`Tests run: 12, Failures: 0, Errors: 0, Skipped: 0` is present, with the count in an
`EXPECTED_TESTS` env var so adding a test forces a deliberate update.

Two things were found and fixed while validating this:

- `mvn ... | tee build.log` silently swallows a Maven failure, because GitHub Actions does **not**
  set `pipefail` for `run` steps unless the shell is declared. Verified locally: `false | tee x`
  exits 0 without `pipefail` and 1 with it. The step now declares `shell: bash` and
  `set -o pipefail`.
- A CI check alone would not protect anyone running Maven directly, so `failIfNoTests` was also
  added to the surefire configuration as an in-build backstop. Confirmed present in
  `help:effective-pom`, and confirmed to actually fire: removing the compiled spec class and
  re-running surefire gives `No tests were executed!` → `BUILD FAILURE` instead of a green build.

The assertion was exercised against a real build log in all three states: passes at 12, fails on a
count change, and fails with an explicit "the suite did not execute" message when no `Tests run:`
line exists.

### 🔐 CVE scan — wired into CI, not executable in this environment

A `cve-scan` job runs `mvn dependency:list` and posts the **resolved** coordinates to the OSV.dev
batch API, failing the job on any finding. Resolved rather than declared coordinates matter here:
almost every version comes from the Boot BOM and never appears in the POM (e.g. `spring-core:7.0.11`,
`groovy:5.0.8`), so scanning `pom.xml` alone would miss most of the tree.

I could not run the scan in this cycle. Network egress from this environment is restricted to the
Maven mirror — `repo1.maven.org` resolves, but `api.osv.dev` and `services.nvd.nist.gov` do not, and
no scanner binary (`grype`, `trivy`, `osv-scanner`, `dependency-check`) is installed. What I did
verify offline: the job's dependency parsing produces 92 well-formed coordinates from the real
`dependency:list` output with none malformed, and the embedded heredoc dedents and executes
correctly as YAML. **The job still needs one live CI run to confirm it talks to OSV as expected.**

Note that the Guava bump in Part 1 (29.0-jre → 33.8.0-jre) clears the two long-standing findings
against the old version, CVE-2020-8908 and CVE-2023-2976 — but that is from knowledge of those
advisories, not from a scan performed here.

### 🧹 Decision: `Sha512ShallowEtagHeaderFilter` should **not** become a production filter

Recommend leaving it unregistered. Three reasons:

1. It is redundant. `FilePointer.getEtag()` already computes a SHA-512 ETag from the file and
   `ExistingFile.response(..)` sets it via `ResponseEntity.eTag(..)`, so responses already carry
   exactly the ETag this filter would compute.
2. It would defeat the core design of this service. `ShallowEtagHeaderFilter` buffers the entire
   response body in memory to hash it. This application deliberately streams downloads through a
   `RateLimiter`-throttled `InputStream` to avoid doing that; registering the filter would negate
   the throttling and risk heap exhaustion on large files.
3. It is currently referenced by nothing — not by production code and not by any test. The file was
   kept (and fixed, since it broke the build) rather than deleted, as deletion was not requested.

### 🔭 Trailing-slash URLs — code checked, traffic data unavailable

Confirmed by inspecting the Spring 7.0.11 jar that `PathMatchConfigurer.setUseTrailingSlashMatch` is
**gone** — not deprecated, removed — so there is no configuration switch to restore the old
behaviour. Confirmed in the source that no mapping declares a trailing slash: the mappings are
`/download`, `/{uuid}` and `/{uuid}/{filename}`. So `/download/{uuid}/` now returns 404 where it
previously matched.

Whether any client actually sends such URLs cannot be determined from this environment — it needs
production access logs. If it turns out they do, the remediation is an explicit additional
`@RequestMapping` value or a redirect filter, not a configuration flag.

### 🚦 Runtime smoke start — not done

`ENABLE_RUNTIME_VALIDATION` is unset here, the repository contains no smoke-start script or any
reference to that variable, and the operating rules for this cycle prohibit executing the built
application as a verification step. So this remains open and is the main outstanding risk: every
claim above rests on compilation, the resolved dependency set and the MockMvc test suite, never on a
live server.

Of the behaviours listed for that smoke test, the existing 12 specs already cover, at MockMvc level:
`GET`/`HEAD` on `/download/{uuid}/{filename}`, `If-None-Match` and `If-Modified-Since` 304 handling,
`Content-Length` and `Content-Type`. Throttling is exercised only incidentally, in that
`ThrottlingInputStream` sits in the served `GET` body path.

**Genuine coverage gap found:** the redirect endpoint `/download/{uuid}` — `DownloadController.redirect`,
which returns `301 MOVED_PERMANENTLY` with a `Location` header — has **no test at all**. Every spec
targets the two-segment `/download/{uuid}/file.txt` path. I did not add one in this cycle because
that would change the test total and conflict with the explicit `Tests run: 12` requirement; adding
it should be a deliberate, paired change with `EXPECTED_TESTS` in the workflow.

## Next steps

- 🚦 Run the smoke start or a staging deployment and exercise the redirect endpoint in particular
  (`GET` and `HEAD` on `/download/{uuid}`), plus throttled downloads of a large file.
- 🧪 Add a spec for `DownloadController.redirect` (301 + `Location`), bumping `EXPECTED_TESTS` in
  `.github/workflows/build.yml` from 12 to 13 in the same change.
- 🔐 Let the `cve-scan` job run once in CI to confirm the OSV call works, then treat its result as
  the authoritative scan.
- 🔭 Grep production access logs for trailing-slash request paths before the first release on
  Spring 7.
- 🪵 **Pre-existing bug, deliberately left untouched (unrelated to this upgrade):**
  `src/main/resources/logback.xml` declares its appender inline inside `<root>` with no `name`
  attribute. Logback reports `ERROR ... AppenderAction - Missing attribute [name] ... near line 9`
  and `WARN ... Ignoring unknown property [encoder]`, and the root logger ends up with **no
  appender** — the application produces no log output. The fix is the standard form: a named
  `<appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">` at configuration level
  plus `<appender-ref ref="CONSOLE"/>` inside `<root>`. Not changed here because it alters runtime
  logging behaviour. Note that `FileSystemStorage` serves this same file as its stub download, so
  editing it changes what the stub returns.
- 🧹 `FileSystemPointer` uses the deprecated Guava `Files.hash`;
  `Hashing.sha512().hashBytes(java.nio.file.Files.readAllBytes(..))` or a `HashingInputStream` is the
  forward-compatible form.
- 📦 If fat-jar packaging (`spring-boot-maven-plugin` repackage) is added later, first fix
  `FileSystemStorage`. It resolves files via `getResource(...).getFile()`, which fails inside a jar.
