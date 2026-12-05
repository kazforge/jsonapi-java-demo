# Spring WebMVC consumer

Wire the JSON:API adapter into Spring MVC without Boot. This example uses a `MockServletContext` and MockMvc instead of starting a server.

## Test

From the repository root with JDK 21:

```sh
./gradlew :examples:spring-webmvc:test
```

## Wiring

`WebMvcConfiguration` creates the Jackson 3 `JsonApi` runtime and registers the MVC adapter. Only controllers annotated with `@JsonApiEndpoint` opt in. Leave `consumes` and `produces` off those mappings: Spring would check them before the adapter negotiates JSON:API media types.

The controller owns IDs and persistence. This example stores nothing and always assigns ID `42`.

See the [standalone setup guide](https://jsonapi.kazforge.com/spring/0.11.0/getting-started/#configure-the-application) for the full setup and the [version catalog](../../gradle/libs.versions.toml) for dependencies. The [0.1.0 verification report](VERIFICATION.md) records the original consumer check.
