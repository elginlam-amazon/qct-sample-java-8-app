# Java 17 upgrade — download-server

Target: **Java 17 on the javax namespace** → Spring Boot **2.7.18** (Spring Framework 5.3.31).
No `javax.*` → `jakarta.*` migration was performed; the whole stack stays on javax
(Tomcat 9.0.83, servlet 4.0). The `jakarta.annotation-api` / `jakarta.xml.bind-api`
artifacts pulled in by Boot 2.7 are the Jakarta EE 8 coordinates that still ship the
`javax.*` packages, so they are not a namespace crossing.

## Result

```
mvn clean verify  ->  BUILD SUCCESS
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
Bytecode: major version 61 (Java 17)
Artifact: target/download-server-0.0.1-SNAPSHOT.jar (Boot executable jar)
```

## Changes

### `pom.xml`

- Parent `spring-boot-starter-parent` **1.2.3.RELEASE → 2.7.18** (last javax Boot line,
  supports Java 17). `java.version` = 17, compiler plugin uses `<release>` and inherits
  its version from the parent (the recipe's hard-pinned `3.16.0` was dropped).
- Removed every hand-pinned `4.1.6.RELEASE` Spring Framework dependency
  (`spring-core/-beans/-context/-context-support/-aop/-web/-webmvc/-expression/-test`)
  and the stale `spring.version=4.1.1.RELEASE` property. All Spring artifacts now resolve
  to 5.3.31 from the Boot BOM; `spring-boot-starter-web` brings them transitively.
  This also removed the duplicate `spring-test` declaration that made the POM invalid
  (`'dependencies.dependency...' must be unique`).
- Dropped explicit versions from the Boot starters so the parent manages them.
- Removed `cglib:cglib-nodep:3.1` — Spring repackages cglib/asm internally since Spring 4.
- Removed the `http://repo.spring.io/milestone/` repository: plain HTTP is blocked by
  Maven's default mirror and nothing needed it.
- Declared `spring-boot-maven-plugin` explicitly (required in Boot 2.x for repackaging;
  version from the parent).
- Test stack rebuilt as a unit (details below): modular `org.codehaus.groovy:groovy`
  (3.0.19, managed), Spock `2.3-groovy-3.0`, `gmavenplus-plugin` 3.0.2, surefire includes.
- `junit-jupiter.version` overridden to `5.9.3` — Spock 2.3 is compiled against the
  JUnit Platform from `junit-bom` 5.9, while Boot 2.7.18 manages 5.8.2.

### `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`

Only compilation error in the Java sources. `ShallowEtagHeaderFilter.generateETagHeaderValue`
changed signature between Spring 4.1 and 5.3:

```java
// before (Spring 4.1)
protected String generateETagHeaderValue(byte[] bytes)
// after (Spring 5.3)
protected String generateETagHeaderValue(InputStream inputStream, boolean isWeak) throws IOException
```

Rewritten against the new signature; it still produces the quoted SHA-512 of the body and
now honours the `W/` weak-ETag prefix the way the Spring base class does.

### `src/test/groovy/com/nurkiewicz/download/DownloadControllerTest.groovy`

`private static final String TEXT_FILE` → `private static String TEXT_FILE` (one word, plus
a comment explaining why). Nothing the spec asserts was changed.

Reason: `groovyc` evaluates a `static final String` initializer **at compile time** and
emits the result as a `ConstantValue` class-file attribute. Because the URL is built from
`FileExamples.TXT_FILE_UUID = UUID.randomUUID()`, the baked constant held a UUID generated
in the *compiler's* JVM, which can never equal the one generated at test runtime — so
`FileStorageStub.findFile` returned `Optional.empty()` and 11 of 12 specs got `404`.
Dropping `final` moves the initializer into `<clinit>` and the UUIDs line up.

## Groovy / Spock test stack

These specs **never ran before this upgrade**: the old POM had `spock 1.0-groovy-2.4` and
`groovy-all 2.4.3` but no Groovy compiler plugin, so `src/test/groovy` was silently never
compiled and surefire reported zero tests. Spock 1.0 / Groovy 2.4 also cannot run on
Java 17. Rebuilt as four coordinated parts:

1. `groovy-all` → modular `org.codehaus.groovy:groovy`, version managed by the Boot parent
   (3.0.19) so Groovy and Spock cannot drift.
2. `gmavenplus-plugin` 3.0.2 with the `compileTests` goal, so `src/test/groovy` is compiled.
3. `spock-core` + `spock-spring` 2.3-groovy-3.0 behind a single `${spock.version}` property.
4. Surefire `<includes>` extended with `**/*Spec.java` — the spec class is
   `DownloadControllerSpec` (the file is `DownloadControllerTest.groovy`), so the default
   `*Test`/`*Tests` patterns would not have picked it up and the build would have looked
   green with zero Groovy tests.

Verified: `Tests run: 12` (non-zero), all passing.

## Next steps (non-blocking)

- **Actuator exposure changed.** Boot 2.x moves endpoints under `/actuator` and exposes
  only `health` (and `info`) over HTTP by default. Anything that scraped `/metrics`,
  `/env`, `/beans`, … needs `management.endpoints.web.exposure.include` set. There is no
  `application.properties`/`yml` in this project, so nothing was migrated; confirm against
  whatever monitoring consumes this service.
- **`HttpMethod` as a controller argument.** `DownloadController.redirect/download` take an
  `HttpMethod` parameter. This resolver still works in Spring 5.3 but was **removed in
  Spring 6 / Boot 3**. Switch to `HttpServletRequest#getMethod()` (or split the GET and
  HEAD mappings) before any future jakarta hop.
- **Old third-party libraries left alone deliberately** (they build and are internally
  consistent, so no gratuitous bumps): `guava:18.0` — `ExistingFile.toMediaType` relies on
  `com.google.common.base.Optional.transform(..).or(..)` and `FileSystemPointer` on the
  deprecated `Files.hash(File, HashFunction)`; `commons-io:2.4` (only `FileUtils.ONE_MB` is
  used). `commons-codec:1.17.2` (set by the recipe) overrides the Boot-managed 1.15 and is
  not referenced by any source file — a candidate for removal.
- **Boot 2.7 is end-of-life.** This is the last javax landing point for Java 17. The move to
  Boot 3.x / jakarta (and Java 21+) should be a separate iteration; the `HttpMethod`
  argument above is the one known source-level blocker.
- The dead `Integer temp = Integer.valueOf("1234");` line in `MainApplication.main` is
  pre-existing and was left untouched.
