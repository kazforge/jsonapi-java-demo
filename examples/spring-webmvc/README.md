# Spring WebMVC consumer

Wire the JSON:API adapter into Spring MVC without Boot. The tests use a `MockServletContext` and
MockMvc, so no server or database is needed.

## Test

From the repository root with JDK 21:

```sh
./gradlew :examples:spring-webmvc:test
```

## Wiring

`WebMvcConfiguration` registers the Jackson 3 `JsonApi` runtime, message converter, media
negotiation interceptors and protocol exception resolver. Only controllers annotated with
`@JsonApiEndpoint` opt in. Leave `consumes` and `produces` off their mappings so the adapter
negotiates JSON:API media types before Spring checks them.

`ArticleController` is stateless: it assigns ID `42` and stores nothing. For a full application
setup, see the [Spring getting-started guide](https://jsonapi.kazforge.com/spring/1.2.0/getting-started/#configure-the-application)
and the [version catalog](../../gradle/libs.versions.toml).
