# Contributing

## Set up

Install Git and JDK 21, fork the repo, and create a branch. Use the Gradle wrapper; you do not need to install Gradle separately. The PostgreSQL integration tests require Docker.

## Check your change

For source or build changes, run from the repository root:

```bash
./gradlew spotlessApply
./gradlew spotlessCheck
./gradlew clean build
```

For Markdown-only changes, check headings, links, and examples. All applicable [CI checks](.github/workflows/build.yml) must pass.

## Open a pull request

Target `main`. Keep the change focused, add tests where they matter, and say what you checked. Use [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/#specification) for PR titles and commit messages.

Use public APIs and released artifacts from Maven Central. Keep dependency versions in the [version catalog](gradle/libs.versions.toml), not in example build files.

For a new example, add it under `examples/`, register it in [settings](settings.gradle.kts) and include its `build` and `clean` tasks in the [root build](build.gradle.kts). Add a focused test and document how to run it.
