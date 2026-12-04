# 📊 Executive Report — Java Version Upgrade

| Field | Value |
| --- | --- |
| Module | `com.nurkiewicz.download:download-server` |
| Iteration | 70 |
| Date | 2026-12-04 |
| Source baseline | Java 8 · Spring Boot 1.2.3.RELEASE · Spring Framework 4.1.6 · Groovy 2.4 · Spock 1.0 |
| Target | **Java 25** · Spring Boot **4.0.10** · Spring Framework **7.0.11** (jakarta) |
| Build result | ✅ `mvn -B clean install` → **BUILD SUCCESS**, zero compilation errors, zero warnings |
| Tests | ✅ **12 / 12** passing (0 failures, 0 errors, 0 skipped) |

---

## 1. 🎯 Executive Summary

The module now builds and tests clean on JDK 25 (Corretto 25.0.5.1) against the Spring Boot
4.0 / Spring Framework 7.0 jakarta line.

This iteration started from a **cold tree**: commit `73556be` ("reset pom.xml to original
version") rolled `pom.xml` back to the Spring Boot 1.2.3 original, and the local Maven
repository (`~/.m2/repository`) was **empty**. The OpenRewrite pass that preceded this run had
re-applied the parent bump to Boot 4.0.10 plus two source edits, but had left the test stack
(Groovy 2.4 / Spock 1.0 / cglib 3.1) un-migrated and had not restored the Groovy compiler
binding. Everything in §4 below was re-derived from scratch rather than carried over.

Net result: **one** genuine compilation error in the codebase (`Sha512ShallowEtagHeaderFilter`),
and a test stack that could not have run on JDK 25 at all. Both resolved.

---

## 2. 🔧 Application Changes

### Phase A — OpenRewrite (automated, pre-existing in the working tree)

| File | Change |
| --- | --- |
| `pom.xml` | Parent → `spring-boot-starter-parent:4.0.10`; `java.version=25`; `maven-compiler-plugin:3.16.0` with `<release>`; `spring-boot-starter-web` → `spring-boot-starter-webmvc`; added `jakarta.servlet:jakarta.servlet-api` (test); added `maven-dependency-plugin:properties` + Surefire `-javaagent:byte-buddy-agent` |
| `MainApplication.java` | `new Integer("1234")` → `Integer.valueOf("1234")` (removal-slated constructor) |
| `DownloadController.java` | Dropped redundant `@Autowired` on the single constructor |

### Phase B — Claude CLI backstop (this run)

The recipe output was treated as best-effort. The following were missed, unreachable or
left inconsistent by the recipe and were completed here.

| Area | Action |
| --- | --- |
| Compilation error | Re-implemented the `ShallowEtagHeaderFilter` extension point against its Spring 7 signature — see §4.1 |
| Test stack | Groovy 2.4 → 5.0.8, Spock 1.0 → 2.5, cglib → byte-buddy — see §4.2 |
| Groovy compilation | Re-bound `gmavenplus-plugin`; the single Spock specification was otherwise never compiled — see §4.3 |
| Surefire discovery | Added `**/*Spec.java` to `<includes>`; `DownloadControllerSpec` matches none of Surefire's defaults — see §4.3 |
| Blocked repository | Removed the plain-HTTP `repo.spring.io/milestone` repository — see §4.4 |
| Stale pins | Removed the `spring.version=4.1.1.RELEASE` property and the `groovy-all:2.4.16` `dependencyManagement` entry; bumped Guava and commons-io — see §4.4 |
| Deprecated API | `Files.hash(File, HashFunction)` → `Files.asByteSource(file).hash(...)` — see §4.5 |

---

## 3. 🧰 Tools Used

| Tool | Version | Purpose |
| --- | --- | --- |
| Amazon Corretto JDK | 25.0.5.1+2-LTS | Target runtime / `--release 25` |
| Apache Maven | 3.9.16 | Build |
| OpenRewrite | (upstream pass) | Automated Java 25 + Boot 4 recipe |
| `gmavenplus-plugin` | 5.1.0 | Groovy 5 joint compilation |
| Maven Surefire | 3.5.6 (Boot-managed) | JUnit Platform 6 provider for Spock |
| Maven Central metadata | — | Version existence probes (every pinned coordinate verified over HTTPS before writing) |
| CodeKB | **unavailable** | No `mcp__codekb__*` tools were exposed in this session; old-code mapping was done by direct file reads |

---

## 4. 💻 Code Changes

### 4.1 The one compilation error — `ShallowEtagHeaderFilter` extension point

`src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java` overrode a
method signature that no longer exists. Spring Framework replaced the buffered byte-array hook
with a streaming one, so the `@Override` no longer resolved:

```
[ERROR] Sha512ShallowEtagHeaderFilter.java:[8,9] method does not override or implement a method from a supertype
```

Verified the real Spring 7.0.11 signature out of the resolved jar rather than guessing:

```
$ javap -protected org/springframework/web/filter/ShallowEtagHeaderFilter.class
  protected java.lang.String generateETagHeaderValue(java.io.InputStream, boolean) throws java.io.IOException;
```

**Before**

```java
@Override
protected String generateETagHeaderValue(byte[] bytes) {
    final HashCode hash = Hashing.sha512().hashBytes(bytes);
    return "\"" + hash + "\"";
}
```

**After**

```java
@Override
protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException {
    final HashCode hash = Hashing.sha512().hashBytes(inputStream.readAllBytes());
    return (isWeak ? "W/\"" : "\"") + hash + "\"";
}
```

The SHA-512 digest and the strong-ETag quoting are byte-for-byte preserved. The `isWeak`
branch is **new behaviour that the old signature could not express** — the framework now asks
the filter to render weak ETags, and emitting a strong ETag for a weak request would be a
protocol violation. The `W/` prefix matches Spring's own implementation.

### 4.2 Dependency reconciliation (the recipe touched none of these)

| Coordinate | Before | After | Rationale |
| --- | --- | --- | --- |
| `org.codehaus.groovy:groovy-all` | 2.4.16 (+ `dependencyManagement` pin) | → `org.apache.groovy:groovy`, **BOM-managed 5.0.8** | Groovy 2.4 cannot read class-file v69. GroupId moved at Groovy 4. Version now comes from the Boot 4 BOM (`groovy.version`), so the explicit pin was deleted rather than re-pinned. |
| `org.spockframework:spock-core` / `spock-spring` | 1.0-groovy-2.4 | **2.5-groovy-5.0** | Spock 1.x is a JUnit 4 runner and is Groovy-2.4-only. 2.5 is the current GA line with a `groovy-5.0` variant. |
| `cglib:cglib-nodep` | 3.1 (compile) | **removed** | Only ever present as Spock 1.x's class-mocking backend. Spock 2.x uses byte-buddy (`1.17.8`, already resolved). cglib 3.1 bundles an ASM that cannot parse JDK 25 bytecode. Verified unreferenced: `grep -rn "cglib" src/` → no hits. |
| `com.google.guava:guava` | 29.0-jre | **33.8.0-jre** | 29.0 predates JDK 25. `-jre` classifier retained — Guava publishes no unclassified artifact, and a bare version is a 404. |
| `commons-io:commons-io` | 2.4 | **2.22.0** | Current release; `FileUtils.ONE_MB` (used by `ExistingFile`) is unchanged. |
| `commons-codec` | no version | unchanged → **1.19.0** | Already BOM-managed; left alone. |
| `spring.version` property | `4.1.1.RELEASE` | **removed** | Dead since the Boot parent arrived — the BOM drives `spring-framework.version`. A stale `4.1.1.RELEASE` string in `<properties>` is a trap for the next reader. |
| `repo.spring.io/milestone` repository | `http://` | **removed** | Maven 3.9 routes all plain-HTTP repositories to `maven-default-http-blocker`. Every coordinate resolves from Central; no milestone artifacts are needed. |

Spock's two legacy `<exclusions>` (`groovy-all`, `junit:junit`) were dropped with them: both
named artifacts are absent from Spock 2.x's dependency graph, so the exclusions were inert.

**Exclusion deliberately kept:** `spring-test` is still excluded from
`spring-boot-starter-test` and declared separately, matching the original build's intent.

### 4.3 The dead test suite — revived

`src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy` was **never executed by
the original build**, for two independent reasons. Both had to be fixed before a single
assertion could run:

1. **No Groovy compiler was bound.** Neither the original pom nor the recipe output declared
   `gmavenplus-plugin`, so `src/test/groovy` was not a source root and the specification was
   never compiled. Bound `addTestSources` + `compileTests`, declared **after**
   `maven-compiler-plugin` so that `default-testCompile` wins the intra-phase ordering race —
   the specification references the Java fixtures `FileExamples` and `FileStorageStub`, so
   `src/test/java` must be on disk first. The dependency is one-directional; no joint
   compilation is required.
2. **Surefire could not see the class.** The file is `DownloadControllerTest.groovy` but the
   class inside it is `DownloadControllerSpec`, and Surefire matches on *class* name. Neither
   `**/*Test.java`, `**/*Tests.java` nor `**/Test*.java` matches `DownloadControllerSpec`, so
   the class would have compiled and then been silently skipped. Added `**/*Spec.java` to
   `<includes>` (the `.java` suffix is correct — Surefire patterns are matched against
   compiled class names). The two default patterns are restated so nothing else is lost.

Result: `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`. All 12 feature assertions —
200 / 404 / 304, ETag match and mismatch, `If-Modified-Since` in all three orderings,
`HEAD` with and without cache, `Content-Length`, `Content-Type` — now genuinely exercise the
upgraded code path.

⚠️ **Compatibility risk that cleared on test, not on paper.** Spock 2.5 is published against
`junit-bom:5.14.4` (JUnit Platform 1.14), while Boot 4.0.10 manages **JUnit 6.0.3**. Spock's
`TestEngine` implementation is therefore running against a platform major it was not compiled
against. It works — all 12 specs pass and Surefire auto-selects
`JUnitPlatformProvider` — and the Boot-managed JUnit 6 was deliberately **not** downgraded to
keep `spring-test` 7.0.11 on its own tested platform. Flagged in §6 as a pin to watch.

### 4.4 Latent defects surfaced, not introduced

| Finding | Status |
| --- | --- |
| `logback.xml` nests `<appender>` inside `<root>` with no `name`, so Logback logs `ERROR ... Missing attribute [name]` and `WARN Ignoring unknown property [encoder]`, and the root logger ends up with **no appender at all** | **Pre-existing, not actioned.** Logback's `AppenderAction` has required `name` since 1.x, so this was equally broken on the 1.1.x baseline. Correct form is a named top-level `<appender>` plus `<appender-ref>` in `<root>`. Left alone as out of scope for a version upgrade; see §6.4. |
| `MainApplication.main` assigns an unused local `Integer temp` | **Pre-existing dead code.** The recipe correctly de-deprecated the constructor call; the useless assignment is original and was left as-is to keep the diff to the upgrade. |

### 4.5 Deprecated-API modernisation

The only deprecation warning in the build was in `FileSystemPointer`:

```
[WARNING] FileSystemPointer.java:[22,41] hash(java.io.File,com.google.common.hash.HashFunction)
          in com.google.common.io.Files has been deprecated
```

```diff
- this.tag = Files.hash(target, Hashing.sha512());
+ this.tag = Files.asByteSource(target).hash(Hashing.sha512());
```

Guava's documented replacement; identical digest. Covered by the ETag specs, which compare
the computed tag against a response header, so a digest change would have failed the build.
The build now compiles **warning-free**.

---

## 5. ⏱️ Time Savings Estimate

| Work item | Manual estimate | Actual |
| --- | --- | --- |
| Parent / plugin / `--release` bump across the pom | 1.0 h | automated (recipe) |
| Identify the Spring 7 `ShallowEtagHeaderFilter` signature change and port the SHA-512 override incl. weak-ETag semantics | 1.5 h | ~10 min |
| Groovy 2.4 → 5, Spock 1.0 → 2.5, cglib removal, version-existence probes against Central | 3.0 h | ~20 min |
| Diagnose why the Spock suite never ran (two independent causes, both silent) | 2.5 h | ~15 min |
| Dependency reconciliation + stale-pin / blocked-repo cleanup | 1.0 h | ~10 min |
| Deprecation sweep | 0.5 h | ~5 min |
| **Total** | **≈ 9.5 h** | **≈ 1 h** |

The highest-value finding is not a line of code: the test suite had been **inert since the
original build**, so every prior green build on this module proved less than it appeared to.

---

## 6. 📝 Next Steps

Non-blocking. Recorded for human review; no item below prevented this iteration from
completing.

### 6.1 ⛔ Validation that is blocked, not merely pending

**CVE scan on resolved coordinates — still impossible in this container.** Re-probed this
iteration; the result is unchanged from iterations 68 and 69:

| Target | Result |
| --- | --- |
| `api.osv.dev` | unreachable (`000`) |
| `services.nvd.nist.gov` | unreachable (`000`) |
| `repo.maven.apache.org` | reachable (`200`) |
| `trivy` / `grype` / `osv-scanner` / `dependency-check` | none installed |

- 🔐 Egress is whitelisted to Maven Central only, so no vulnerability database can be
  queried. **Must run in CI**, against the **resolved** coordinates (`mvn dependency:list`),
  never the declared ones.
- ⚠️ **The carried-forward `jackson-bom.version` advice does not apply to this project.**
  Boot 4.0.10 resolves Jackson **3.1.8 under `tools.jackson.core`** — a different artifact
  lineage from the `com.fasterxml.jackson.core:jackson-databind` 2.x advisories in those
  notes. Only `com.fasterxml.jackson.core:jackson-annotations:2.21` (transitive,
  BOM-managed via `jackson-2-bom.version`) remains on the 2.x line. Overriding
  `jackson-bom.version` here would have no effect on the 2.x artifact.
- Equally, the carried-forward `logback.version` / `assertj.version` / `xmlunit2.version` /
  `json-smart.version` overrides are **unnecessary on this BOM**: Boot 4.0.10 already manages
  logback `1.5.38`, assertj `3.27.7`, xmlunit2 `2.10.4` and json-smart `2.6.1` — at or above
  every version those notes recommended. No override was added.

### 6.2 📌 Pin to watch — Spock vs. JUnit Platform major

- Spock `2.5-groovy-5.0` is compiled against JUnit Platform **1.14**; this build runs it on
  Boot-managed JUnit **6.0.3**. All 12 specs pass today (see §4.3), but this pairing is not
  certified by either project.
- 🔁 **Re-verify on every Boot 4.0.x patch bump**, and watch for a Spock release that declares
  JUnit 6 support. Do **not** react by pinning `junit-jupiter.version` back to 5.x — that
  would drag `spring-test` 7.0.11 off its own tested platform. If Spock does break, prefer
  a newer Spock.

### 6.3 📦 Fat-jar packaging — ordering constraint still holds

- `spring-boot-maven-plugin` is **not declared**; only `jar:3.4.2:jar` runs, so `install`
  produces a plain, non-executable jar (14 KB). This matches the original build exactly and
  was again left alone.
- ⚠️ **Do not reverse the order.** Adding `repackage` would *expose* a latent defect rather
  than fix one: `FileSystemStorage` resolves its file via
  `new File(getClass().getResource("/logback.xml").getFile())`, which cannot work from inside
  a packaged jar (and already breaks on paths containing spaces). **Fix storage before or
  together with enabling fat-jar packaging, never after.**

### 6.4 🔭 Validation recommended before release

- 🔁 Re-run `mvn -B clean install` on JDK 25 in **clean CI**. This iteration *did* build from
  a genuinely empty `~/.m2`, which is stronger evidence than iteration 69 had, but CI should
  still own the gate.
- 🪵 **Fix `logback.xml` (§4.4).** The root logger currently has no appender, so the
  application emits **no application logs at all** at runtime. This is pre-existing, but it
  means any runtime verification of this service is flying blind, and it will mislead whoever
  does the first production smoke test. Low effort, high value, and it is the one §4.4 item
  worth doing before release rather than after.
- 🔭 **Confirm trailing-slash behaviour against real client traffic.** Spring Framework 6+
  removed trailing-slash matching, so `/download/{uuid}/` no longer matches `/download/{uuid}`.
  Neither of the two routes depends on it, but no test can prove what external callers send.
- 🧵 **Consider `spring.threads.virtual.enabled=true`** on JDK 25 for this blocking,
  download-heavy workload. Not enabled: `ThrottlingInputStream` blocks on a Guava
  `RateLimiter`, and carrier-thread pinning needs a load test first.
- 📅 `@RequestHeader(IF_MODIFIED_SINCE) Optional<Date>` still binds through Spring's
  `ObjectToObjectConverter` → the **deprecated** `new Date(String)` constructor. It works on
  Spring 7 and three specs cover it, but it is one JDK deprecation-for-removal away from
  breaking. Migrating the two handler signatures to `Optional<Instant>` or
  `@RequestHeader(IF_MODIFIED_SINCE) Optional<ZonedDateTime>` would remove the exposure.

### 6.5 🗂️ Improvement recommendations (owner decisions, deliberately not actioned)

- 🗂️ **Replace the `FileSystemStorage` stub before production.** Its own javadoc says
  *"Replace with real implementation"*: it returns `logback.xml` for **any** UUID. A real fix
  means moving `FilePointer` off `java.io.File` onto a Spring `Resource` / Guava `ByteSource`
  — an architecture change, not a migration step. ⚠️ Masked in tests because the `test`
  profile substitutes `FileStorageStub`.
- 🏷️ **Rename `DownloadControllerTest.groovy` → `DownloadControllerSpec.groovy`.** The
  file/class mismatch is what made the suite invisible to Surefire (§4.3). Renaming the file
  to match the class would let the `**/*Spec.java` include be understood at a glance instead
  of looking like an arbitrary pattern.
- 🧹 Delete the unused `Integer temp` local in `MainApplication.main` (§4.4) — assigned, never
  read; a migration-tooling marker.
- 🏷️ **Decide the fate of `Sha512ShallowEtagHeaderFilter`.** Now correct and compiling (§4.1),
  but still a **test-scoped class registered as a filter nowhere**, living in an
  `org.springframework.web.filter` package purely to reach a `protected` method. Either
  promote it to `src/main/java` with a `FilterRegistrationBean`, or delete it. Carried
  forward unactioned from iteration 69: promoting it would add ETag filtering to the running
  application, which is a functional change rather than a migration step, and deleting a test
  source is out of bounds for this run.
- 🧹 **`commons-codec` is declared but unused.** Re-verified this iteration:
  `grep -rn "codec\|DigestUtils\|Base64" src/` → no hits. All hashing goes through Guava's
  `Hashing`. Removal candidate, but BOM-managed at 1.19.0 so it is not stale and costs
  nothing to leave.
- 🧽 **Pruning the redundant `org.springframework:*` declarations — exactly 7 of the 9.**
  ⚠️ **Re-verified against Boot 4.0.10 / Spring 7.0.11 this iteration**, not copied forward:
  resolving `spring-boot-starter-webmvc` in isolation supplies `spring-core`, `spring-context`,
  `spring-web`, `spring-beans`, `spring-webmvc`, `spring-aop` and `spring-expression`
  transitively — and **`spring-context-support` is absent from that list, so it must stay**
  as an explicit declaration. **`spring-test` must also stay**, because this POM excludes it
  from `spring-boot-starter-test`. All are versionless and BOM-managed, so this is purely
  cosmetic; a future iteration that prunes all 9 will break the build.
- 🤖 **Re-index CodeKB for this module.** No `mcp__codekb__*` tools were available this
  session, so the old-code mapping step was done by direct file reads. Fine at this module's
  size (8 main + 4 test sources); would not scale.

### 6.6 ⬆️ Spring Boot line

- The build is on **4.0.10**, which is the **latest patch of the `4.0` line** — confirmed
  against Central's `maven-metadata.xml` (`4.0.0` … `4.0.10`, no `4.0.11`). `4.0` is the
  target line selected for this upgrade, which maps to Spring Framework 7.0.
- Current Boot release is **4.2.0** (`4.1.3` and `4.2.0` are GA). Moving up was deliberately
  **not** done, consistent with iteration 69: the 4.0 line builds, is internally consistent,
  and the standing guidance is to avoid gratuitous bumps.
- 🔁 Revisit if the 4.0 line falls out of support, or if §6.1's CVE scan forces it.

---

## Verification results

| Check | Command | Result |
| --- | --- | --- |
| Clean compile | `mvn -B clean test-compile` | ✅ 8 main + 3 Java test + 1 Groovy test source compiled, **0 errors, 0 warnings** |
| Unit tests | `mvn -B clean test` | ✅ **12 / 12** passing, 0 failures, 0 errors, 0 skipped |
| Full lifecycle | `mvn -B clean install` | ✅ **BUILD SUCCESS** from an empty `~/.m2` |
| Namespace guardrail | `grep -rn "javax\." src/` | ✅ no hits — no Java EE `javax.*` API anywhere in sources |
| Dependency consistency | `mvn -B dependency:list -DincludeScope=test` | ✅ see below |

**Resolved stack — single, consistent jakarta line, no mixed or stale artifacts:**

| Component | Resolved |
| --- | --- |
| Spring Boot | 4.0.10 |
| Spring Framework | 7.0.11 |
| Jakarta APIs | `jakarta.servlet` 6.1.0 · `jakarta.annotation` 3.0.0 · `jakarta.activation` 2.1.4 · `jakarta.xml.bind` 4.0.5 |
| Tomcat embed | 11.0.27 |
| Jackson | `tools.jackson.core` 3.1.8 (+ `jackson-annotations` 2.21, BOM-managed) |
| Logging | logback 1.5.38 · slf4j 2.0.20 · log4j-to-slf4j 2.25.5 |
| Test stack | JUnit 6.0.3 · Spock 2.5-groovy-5.0 · Groovy 5.0.8 · Mockito 5.20.0 · byte-buddy 1.17.8 |
| Guava / commons | guava 33.8.0-jre · commons-io 2.22.0 · commons-codec 1.19.0 |

No `javax.*` Java EE artifact, no `cglib`, no `groovy-all`, and no explicit version remaining
on any BOM-managed coordinate.

> Per the standing instruction, the built application was **not executed** for verification —
> compilation and the unit-test suite were used instead.

## Tests

No test was deleted, commented out, disabled, skipped, or weakened. The one test-source edit
(§4.1) was required by the upgrade itself — a changed Spring extension-point signature — and
preserves what the class computes. The net change to test coverage is **+12 executing specs**,
from 0.
