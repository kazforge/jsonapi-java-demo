# Spring Boot reference application

An article publishing API built with the JSON:API Spring Boot starter, Springdoc and PostgreSQL.
The [version catalog](../../gradle/libs.versions.toml) lists the dependencies.

## Run locally

Install JDK 21 and Docker with the Compose plugin. From the repository root:

```sh
docker compose -f examples/spring-boot/compose.yaml up -d --wait
./gradlew :examples:spring-boot:bootRun
```

Liquibase creates the schema and loads sample people and articles. Fetch the seeded articles with
their authors and reviewers:

```sh
curl -fsS 'http://localhost:8080/articles?include=author,reviewers' \
  -H 'Accept: application/vnd.api+json'
```

If port 5432 is busy, set `POSTGRES_PORT` for both commands. To stop PostgreSQL and delete the demo
data, run `docker compose -f examples/spring-boot/compose.yaml down -v`.

## Explore the API

Browse operations and schemas in [Swagger UI](http://localhost:8080/swagger-ui/index.html), or read
the generated document at [/v3/api-docs](http://localhost:8080/v3/api-docs).
[`requests.http`](requests.http) has runnable examples for filtering and paging articles, creating
and patching them, changing relationships, and triggering validation and conflict errors. Seeded
UUIDs are defined as variables at the top of that file.

Library guides:

- [Resources](https://jsonapi.kazforge.com/core/1.3.1/resources/) and
  [PATCH](https://jsonapi.kazforge.com/core/1.3.1/patches/) in Core
- [Relationships](https://jsonapi.kazforge.com/spring/1.2.0/relationships/),
  [queries and representation](https://jsonapi.kazforge.com/spring/1.2.0/queries-and-representation/),
  and [validation and errors](https://jsonapi.kazforge.com/spring/1.2.0/validation-and-errors/) in Spring
- [OpenAPI with Springdoc](https://jsonapi.kazforge.com/spring/1.2.0/springdoc/)

## Test

```sh
./gradlew :examples:spring-boot:test
```

The HTTP tests use PostgreSQL 17 through Testcontainers and require Docker.
