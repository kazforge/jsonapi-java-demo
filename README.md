# jsonapi-java-demo

[![Build](https://github.com/kazforge/jsonapi-java-demo/actions/workflows/build.yml/badge.svg)](https://github.com/kazforge/jsonapi-java-demo/actions/workflows/build.yml)

Examples for [jsonapi-java](https://jsonapi.kazforge.com/) using released Maven Central artifacts.

## Get started

Run the [Spring Boot reference app](examples/spring-boot/README.md#run-locally) with Java 21 and
Docker Compose. Once it is running, try the requests in
[`requests.http`](examples/spring-boot/requests.http) or open
[Swagger UI](http://localhost:8080/swagger-ui/index.html).

## Other examples

- [Spring WebMVC without Boot](examples/spring-webmvc/README.md): manual adapter wiring tested with MockMvc.
- [Core with Jackson 3](examples/jackson3-basic/): map an article without Spring. Run `./gradlew :examples:jackson3-basic:run`.

## Contribute

[Build and contribute](CONTRIBUTING.md) · [Library security reporting](https://github.com/kazforge/jsonapi-java/blob/main/SECURITY.md)

## License

[Apache License 2.0](LICENSE).
