# Publishing API with Spring Boot

A small article publishing service built with [jsonapi-java](https://jsonapi.kazforge.com/) and Spring
Boot. Articles have authors and reviewers, so you can try related resources, compound documents,
filtering and paging, partial updates and relationship endpoints in one place.

## Run locally

Install JDK 21 and Docker with the Compose plugin. From the repository root:

```sh
docker compose -f examples/spring-boot/compose.yaml up -d --wait
./gradlew :examples:spring-boot:bootRun
```

Sample articles and people are available on startup. If port 5432 is already in use, prefix both
commands with `POSTGRES_PORT=5433` (or another free port). To stop PostgreSQL and remove its data:

```sh
docker compose -f examples/spring-boot/compose.yaml down -v
```

## Try the API

Fetch the sample articles with their authors and reviewers included:

```sh
curl -fsS 'http://localhost:8080/articles?include=author,reviewers' \
  -H 'Accept: application/vnd.api+json'
```

The response has the articles in `data` and the people in `included`. Browse every operation and
schema in [Swagger UI](http://localhost:8080/swagger-ui/index.html), or read the generated document at
[/v3/api-docs](http://localhost:8080/v3/api-docs).

[`requests.http`](requests.http) has more requests to send from your IDE: creating a draft, updating
its title and body, clearing and restoring its author, and managing reviewers. It also includes
requests that fail validation or conflict with a publishing rule, such as publishing without an
author. Sample IDs are defined as variables at the top of the file.

## Test

From the repository root, with Docker running:

```sh
./gradlew :examples:spring-boot:test
```

The tests start their own PostgreSQL database and exercise the API over HTTP.

To build an API like this yourself, start with the library guides for
[Core](https://jsonapi.kazforge.com/core/latest/) and
[Spring](https://jsonapi.kazforge.com/spring/latest/), and the
[Springdoc guide](https://jsonapi.kazforge.com/spring/latest/springdoc/) for OpenAPI.
