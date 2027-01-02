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
show single resources, collections, and create requests that return `201 Created` with a `Location`
header. The stateless controller supplies article ID `42`, and the adapter rejects a client-supplied
`data.id` with a JSON:API `403 Forbidden` response.

To wire your own Spring MVC application, follow the
[Spring getting-started guide](https://jsonapi.kazforge.com/spring/latest/getting-started/) and
compare it with [`WebMvcConfiguration`](src/main/java/com/kazforge/jsonapi/demo/spring/WebMvcConfiguration.java).
