# Repository guide

## Start here

- Use the [README](README.md) to choose an example and [CONTRIBUTING](CONTRIBUTING.md#set-up) to set up the build.
- The publishing API starts in [PublishingApplication](examples/spring-boot/src/main/java/com/kazforge/jsonapi/demo/PublishingApplication.java).
  Follow the [local run guide](examples/spring-boot/README.md#run-locally) for PostgreSQL and `bootRun`,
  then use [requests.http](examples/spring-boot/requests.http) to exercise reads and writes.

## Engineering

- Prefer the smallest readable solution using standard Java and Spring features. Look for code
  to delete first. Reuse logic when it stays clear, and add abstractions only for a demonstrated need.
  Always use braces for control structures. Keep tests direct and avoid adding a test DSL.
- Keep publishing rules, query execution, and persistence in the app. Use public Core APIs for
  JSON:API documents and Spring's JSON:API adapter for HTTP handling. Fix shared library behavior upstream.
- Prefer released Core and Spring artifacts from Maven Central. Use the
  [version catalog](gradle/libs.versions.toml) for dependency versions.

## Verification

- Test API changes through HTTP and assert what clients see, such as status, headers, and JSON:API
  documents. Use the [Boot tests](examples/spring-boot/src/test/java/) and
  `./gradlew :examples:spring-boot:test`. The HTTP tests start PostgreSQL with Testcontainers and require Docker.
- For smaller examples, use the [standalone MVC tests](examples/spring-webmvc/src/test/java/)
  with `./gradlew :examples:spring-webmvc:test` or the [Jackson tests](examples/jackson3-basic/src/test/java/)
  with `./gradlew :examples:jackson3-basic:test`.
- Follow the [contributor checks](CONTRIBUTING.md#check-your-change). For Markdown-only changes,
  check headings, links, and examples and skip local Gradle runs. Keep applicable
  [CI checks](.github/workflows/build.yml), including Gradle wrapper validation, enabled.
  Follow the README's [security reporting link](README.md#contribute) for vulnerabilities.
  Get maintainer authorization before merging or releasing.

## Documentation

Write in plain English and lead with the reader's task. Keep setup and usage in the READMEs,
HTTP examples in `requests.http`, and behavior checks in tests. Link to the library guides for
library contracts. Use Javadoc for non-obvious contracts and comments to explain decisions.
Update docs when usage or behavior changes, and keep runnable examples in sync.
