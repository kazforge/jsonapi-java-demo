# jsonapi-java-demo

[![Build](https://github.com/kazforge/jsonapi-java-demo/actions/workflows/build.yml/badge.svg)](https://github.com/kazforge/jsonapi-java-demo/actions/workflows/build.yml)

Try out [jsonapi-java](https://jsonapi.kazforge.com/) with examples that use its published Maven Central
artifacts. The main showcase is an article publishing API built with Spring Boot and PostgreSQL, with
two smaller examples for Jackson 3 and Spring MVC without Boot.

## Start with the publishing API

You need JDK 21 and Docker with Compose. From the repository root, start PostgreSQL and the app:

```sh
docker compose -f examples/spring-boot/compose.yaml up -d --wait
./gradlew :examples:spring-boot:bootRun
```

Sample articles and people are available on startup. Once the app is running, open
[Swagger UI](http://localhost:8080/swagger-ui/index.html) or follow
[`requests.http`](examples/spring-boot/requests.http) to create and update articles, change authors
and reviewers, and try filter and page parameters. The
[Spring Boot README](examples/spring-boot/README.md#run-locally) has a first `curl` request, tests
and shutdown steps.

## Smaller examples

- [Core with Jackson 3](examples/jackson3-basic/): serialize and deserialize an annotated record
  without Spring. Run `./gradlew :examples:jackson3-basic:run` to print the JSON:API document and the
  record read back from it.
- [Spring MVC without Boot](examples/spring-webmvc/README.md): wire the adapter into a small Spring MVC
  app by hand and exercise it with MockMvc tests.

## Contribute

[Build and contribute](CONTRIBUTING.md) · [Library security reporting](https://github.com/kazforge/jsonapi-java/blob/main/SECURITY.md)

## License

[Apache License 2.0](LICENSE).
