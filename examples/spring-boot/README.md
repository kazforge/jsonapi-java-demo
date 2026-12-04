# Spring Boot reference application

A runnable Article/Person publishing API that consumes the released
`com.kazforge:jsonapi-java-spring-boot-starter` **0.11.0** from Maven Central.
The starter brings in Core **0.9.0**; the Spring Boot BOM manages Spring Framework
and Jackson versions. See the [version catalog](../../gradle/libs.versions.toml).

Spring Data executes filtering, sorting and paging; the application owns
transactions, publication rules and representation shape.

## Run locally

Install JDK 21 and Docker with the Compose plugin. From the repository root:

```sh
docker compose -f examples/spring-boot/compose.yaml up -d --wait
./gradlew :examples:spring-boot:bootRun
```

Liquibase creates the schema and seeds the data on the first start; Hibernate
validates the schema and open-in-view is disabled. The Compose volume keeps data
across restarts. If port 5432 is taken, set `POSTGRES_PORT` for both commands.
Stop and reset with:

```sh
docker compose -f examples/spring-boot/compose.yaml down -v
```

```sh
curl -fsS 'http://localhost:8080/articles?include=author,reviewers' \
  -H 'Accept: application/vnd.api+json'

curl -fsS 'http://localhost:8080/articles?filter%5Bstatus%5D=PUBLISHED&sort=-title&page%5Bsize%5D=1&fields%5Barticles%5D=title,author' \
  -H 'Accept: application/vnd.api+json'
```

[requests.http](requests.http) walks through the seeded data, create, PATCH,
relationship mutations, validation and delete.

## Seed data

| Resource | ID | Notes |
| --- | --- | --- |
| Person | `11111111-1111-4111-8111-111111111111` | Ada Lovelace |
| Person | `22222222-2222-4222-8222-222222222222` | Grace Hopper |
| Person | `33333333-3333-4333-8333-333333333333` | Ursula K. Le Guin |
| Article | `aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1` | Draft notes, draft, no author |
| Article | `aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2` | API guide, published, Ada, reviewers Grace and Ursula |
| Article | `aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa3` | Editorial guide, published, Grace, reviewer Ada |

## API

| Path | Methods | Result |
| --- | --- | --- |
| `/articles` | `GET`, `POST` | Paged articles; create returns `201` and `Location` |
| `/articles/{id}` | `GET`, `PATCH`, `DELETE` | Resource; PATCH returns `200`, DELETE `204` |
| `/people`, `/people/{id}` | `GET` | Seeded people resources |
| `/articles/{id}/author`, `/articles/{id}/reviewers` | `GET` | Related people resources |
| `/articles/{id}/relationships/author` | `GET`, `PATCH` | To-one linkage; `{"data":null}` clears |
| `/articles/{id}/relationships/reviewers` | `GET`, `PATCH`, `POST`, `DELETE` | Replace, add or remove to-many linkage |

Relationship mutations return `204`. Adding existing reviewers and removing
absent reviewers are idempotent. Removing linkage never deletes people.

- Omit `data.id` on create; the server assigns a UUID.
- `title` is required (maximum 200 characters), `body` is nullable and `status`
  defaults to `DRAFT`. A published article requires an author; publishing without
  one, or clearing the author while published, returns `409`.
- Resource PATCH requires the addressed type and an exact, case-sensitive ID
  match. Omit members to leave them unchanged. Use `null` to clear `body` or
  `author`, and `[]` to clear reviewers.
- `GET /articles` accepts `filter[status]`, `sort=title,-status` and
  `page[number]`/`page[size]` (default 1/20, maximum 100). Sorting always breaks
  ties by ID. `meta.total` counts matches and page links preserve the rest of the
  query.
- `include=author,reviewers` is explicitly allowed. `fields[articles]` and
  `fields[people]` apply sparse fieldsets. Relationship linkage endpoints return
  identifiers; related-resource endpoints return complete people.
- `GET /articles/{id}/author` returns `200 {"data":null}` for an article with no
  author and `404` for a missing article.

Article requests bind typed person references to UUIDs. Responses use
ID-only references for linkage and complete people for includes. The application
loads requested people in one batch; mapping does not fetch people.

## Test

```sh
./gradlew :examples:spring-boot:test
```

The HTTP tests use PostgreSQL 17 through Testcontainers and require Docker.

Library guides: [Typed resource references](https://jsonapi.kazforge.com/core/0.9.0/resources/#typed-resource-references) ·
[Validation and errors](https://jsonapi.kazforge.com/spring/0.11.0/validation-and-errors/)
