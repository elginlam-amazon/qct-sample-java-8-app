# Java 17 upgrade summary

## Result
- `mvn clean test` builds with zero compilation errors on Java 17 (`release 17`).
- `DownloadControllerSpec` runs 12 tests, 0 failures. Before this change the Spock spec was never compiled, so the build reported 0 tests.
- Spring Framework resolves to 5.3.39 for every `org.springframework:*` artifact. The app stays on the javax namespace.

## Changes
- `pom.xml`
  - Spring Boot parent 1.2.3.RELEASE -> 2.7.18, the last javax line that supports Java 17. Spring Framework 4.1 cannot read Java 17 class files at runtime.
  - Pinned `spring-framework.version` to 5.3.39.
  - Removed the hard-coded 4.1.6.RELEASE Spring module versions, the duplicate `spring-test` declarations, the unused `spring.version` property and `cglib-nodep`. Spring 5 repackages cglib inside spring-core. The Boot BOM now manages the versions.
  - Spock 1.0-groovy-2.4 -> 2.3-groovy-3.0, and `groovy-all` 2.4.3 -> `org.codehaus.groovy:groovy` (3.0.19, Boot-managed, test scope).
  - Added `gmavenplus-plugin` 3.0.2 so the Groovy specs compile. Surefire now also includes `*Spec` classes.
- `Sha512ShallowEtagHeaderFilter` (test): moved to the Spring 5 override `generateETagHeaderValue(InputStream, boolean isWeak)`. It still produces a SHA-512 ETag.
- `DownloadControllerTest.groovy`: `TEXT_FILE` is now `static` instead of `static final`. Groovy 3 inlined the `static final String` at compile time, which froze a random UUID that did not match `FileExamples.TXT_FILE_UUID` at runtime. The assertions are unchanged.
- OpenRewrite changes that were kept: `java.version` 17, maven-compiler-plugin 3.16.0, commons-codec 1.17.2, and `Integer.valueOf` in `MainApplication`.

## Next steps
- The `repo.spring.io/milestone` repository uses plain `http://`, and no dependency needs it. Consider removing it or switching it to https.
- Guava 18.0 and commons-io 2.4 still work but are old. Consider upgrading them in a follow-up.
- Boot 2.7 / Spring 5.3 are out of OSS support. Plan a later move to Boot 3.x (jakarta) when the project can change namespaces.
- `Sha512ShallowEtagHeaderFilter` still lives in the `org.springframework.web.filter` package. It now uses only protected API, so it could move into the project's own package.
