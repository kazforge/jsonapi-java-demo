# Spring MVC without Boot

A small example of using jsonapi-java's WebMVC adapter directly in a Spring MVC application. It pairs
JSON:API article endpoints with ordinary MVC endpoints so you can see how `@JsonApiEndpoint` selects
which controllers use JSON:API.

## Run the tests

You need JDK 21 and no running server or database. From the repository root:

```sh
./gradlew :examples:spring-webmvc:test
```

The MockMvc tests in
[`WebMvcIntegrationTest`](src/test/java/com/kazforge/jsonapi/demo/spring/WebMvcIntegrationTest.java)
show single resources, collections and create requests with a `Location` header, plus JSON:API error
responses for invalid input. The sample controller is stateless: it always returns article ID `42`
and stores nothing.

To wire your own Spring MVC application, follow the
[Spring getting-started guide](https://jsonapi.kazforge.com/spring/latest/getting-started/) and
compare it with [`WebMvcConfiguration`](src/main/java/com/kazforge/jsonapi/demo/spring/WebMvcConfiguration.java).
