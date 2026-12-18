# Spring Boot reference application

An article publishing API built with the released JSON:API Spring Boot starter and PostgreSQL. The [version catalog](../../gradle/libs.versions.toml) lists the dependencies.

## Run locally

Install JDK 21 and Docker with the Compose plugin. From the repository root:

```sh
docker compose -f examples/spring-boot/compose.yaml up -d --wait
./gradlew :examples:spring-boot:bootRun
```

Once the app starts, fetch the seeded articles with their authors and reviewers:

```sh
curl -fsS 'http://localhost:8080/articles?include=author,reviewers' \
  -H 'Accept: application/vnd.api+json'
```

Next, use [`requests.http`](requests.http) to filter the list, create a draft, update it, and change its relationships.

Liquibase creates the schema and seeds the data. If port 5432 is busy, set `POSTGRES_PORT` for both startup commands. To stop PostgreSQL and delete the demo data, run:

```sh
docker compose -f examples/spring-boot/compose.yaml down -v
```

## Optional OpenAPI preview

The default build uses the released starter. To try the draft integration, start PostgreSQL
as above and point Gradle at the unpacked private preview repository. The bundle supplies
matching Core and Spring snapshots. Only JSON:API snapshot coordinates use this directory.

```sh
./gradlew -PjsonapiPreviewRepository=/absolute/path/to/KAZ-14/repository :examples:spring-boot:bootRun
```

Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) or inspect
[/v3/api-docs](http://localhost:8080/v3/api-docs). Compare article POST, PATCH and
collection GET with [requests.http](requests.http). Typed query parameters, business
errors and relationship routes still need application documentation.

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
- The [PATCH DTO](src/main/java/com/kazforge/jsonapi/demo/dto/ArticlePatchRequest.java)
  uses ordinary `String` and `ArticleStatus` fields for `title` and `status`.
  Java `null` means omitted. Explicit JSON `null` returns `400 UNSUPPORTED_ATTRIBUTE_VALUE`
  with a pointer to the attribute. A blank title still returns `400 INVALID_FIELD`.
  [`PatchPresence`](https://jsonapi.kazforge.com/core/1.1.0/patches/#typed-update-presence)
  distinguishes omitted `body` and relationships from explicit updates and clears.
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

Library guides: [Typed resource references](https://jsonapi.kazforge.com/core/1.1.0/resources/#typed-resource-references) ·
[Validation and errors](https://jsonapi.kazforge.com/spring/1.1.0/validation-and-errors/)
