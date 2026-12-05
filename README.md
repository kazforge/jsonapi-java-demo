# jsonapi-java-demo

[![Build](https://github.com/kazforge/jsonapi-java-demo/actions/workflows/build.yml/badge.svg)](https://github.com/kazforge/jsonapi-java-demo/actions/workflows/build.yml)

Run examples of [jsonapi-java](https://jsonapi.kazforge.com/) with released artifacts from Maven Central.

## Get started

[Run the Spring Boot reference app](examples/spring-boot/README.md#run-locally) with Java 21 and Docker Compose. The guide starts PostgreSQL and the app, then sends a request for articles with their authors and reviewers. Once that works, try creating and updating an article with [`requests.http`](examples/spring-boot/requests.http).

## Other examples

- [Standalone Spring WebMVC](examples/spring-webmvc/README.md): wire the adapter without Boot and test it with MockMvc.
- [Core with Jackson 3](examples/jackson3-basic/): map an article without Spring. Run `./gradlew :examples:jackson3-basic:run`.

## Contribute

[Build and contribute](CONTRIBUTING.md) · [Library security reporting](https://github.com/kazforge/jsonapi-java/blob/main/SECURITY.md)

## License

[Apache License 2.0](LICENSE).
