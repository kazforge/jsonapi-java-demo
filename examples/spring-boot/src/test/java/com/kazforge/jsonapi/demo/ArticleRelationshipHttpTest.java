package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class ArticleRelationshipHttpTest extends HttpIntegrationTest {
  @Test
  void readsAndMutatesAuthorLinkage() {
    String id = createArticle(draftDocument("Author cycle"));
    String linkage = "/articles/" + id + "/relationships/author";

    assertThat(getJson(linkage).path("data").isNull()).isTrue();
    var empty = getJson("/articles/" + id + "/author");
    assertThat(empty.path("data").isNull()).isTrue();
    var emptyIncluded = getJson("/articles/" + id + "/author?include=").path("included");
    assertThat(emptyIncluded.isArray()).isTrue();
    assertThat(emptyIncluded.isEmpty()).isTrue();
    expectError(
        client.get().uri(URI.create("/articles/" + id + "/author?include=unknown")).exchange(),
        400,
        "DISALLOWED_INCLUDE_PATH");

    client
        .patch()
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body("{\"data\":{\"type\":\"people\",\"id\":\"%s\"}}".formatted(SeedData.ADA))
        .exchange()
        .expectStatus()
        .isNoContent();

    var set = getJson(linkage);
    assertThat(set.at("/data/id").asString()).isEqualTo(SeedData.ADA.toString());
    assertThat(set.path("data").has("attributes")).isFalse();
    assertThat(getJson("/articles/" + id + "/author").at("/data/attributes/name").asString())
        .isEqualTo("Ada Lovelace");
    assertThat(
            getJson("/articles/" + id + "/author?fields%5Bpeople%5D=")
                .path("data")
                .has("attributes"))
        .isFalse();

    var articleAuthor = article(id).at("/data/relationships/author/data");
    assertThat(articleAuthor.at("/id").asString()).isEqualTo(SeedData.ADA.toString());
    assertThat(articleAuthor.has("attributes")).isFalse();
    expectError(
        client.get().uri(URI.create("/articles/" + id + "/author?include=unknown")).exchange(),
        400,
        "DISALLOWED_INCLUDE_PATH");

    client
        .patch()
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body("{\"data\":null}")
        .exchange()
        .expectStatus()
        .isNoContent();
    assertThat(getJson(linkage).path("data").isNull()).isTrue();
  }

  @Test
  void replacesAddsAndRemovesReviewersIdempotently() {
    String id = createArticle(draftDocument("Review cycle"));
    String linkage = "/articles/" + id + "/relationships/reviewers";

    client
        .patch()
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body(linkage(SeedData.GRACE))
        .exchange()
        .expectStatus()
        .isNoContent();
    client
        .post()
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body(linkage(SeedData.ADA, SeedData.GRACE))
        .exchange()
        .expectStatus()
        .isNoContent();
    client
        .post()
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body(linkage(SeedData.GRACE))
        .exchange()
        .expectStatus()
        .isNoContent();

    assertThat(ids(getJson(linkage).path("data")))
        .containsExactly(SeedData.ADA.toString(), SeedData.GRACE.toString());
    var related = getJson("/articles/" + id + "/reviewers");
    assertThat(ids(related.path("data")))
        .containsExactly(SeedData.ADA.toString(), SeedData.GRACE.toString());
    assertThat(related.at("/data/1/attributes/name").asString()).isEqualTo("Grace Hopper");

    client
        .method(HttpMethod.DELETE)
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body(linkage(SeedData.ADA, SeedData.URSULA))
        .exchange()
        .expectStatus()
        .isNoContent();
    client
        .method(HttpMethod.DELETE)
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body(linkage(SeedData.ADA))
        .exchange()
        .expectStatus()
        .isNoContent();
    assertThat(ids(getJson(linkage).path("data"))).containsExactly(SeedData.GRACE.toString());

    client
        .patch()
        .uri(linkage)
        .contentType(JSON_API_TYPE)
        .body(linkage())
        .exchange()
        .expectStatus()
        .isNoContent();
    assertThat(ids(getJson(linkage).path("data"))).isEmpty();
    assertThat(ids(getJson("/articles/" + id + "/reviewers").path("data"))).isEmpty();
    assertThat(ids(getJson("/people").path("data")))
        .containsExactly(
            SeedData.ADA.toString(), SeedData.GRACE.toString(), SeedData.URSULA.toString());
  }

  @Test
  void validatesPersonIdentifiersAndKeepsPeopleIntact() {
    String id = createArticle(draftDocument("Identifier validation"));
    String author = "/articles/" + id + "/relationships/author";

    expectError(
        client
            .patch()
            .uri(author)
            .contentType(JSON_API_TYPE)
            .body("{\"data\":{\"type\":\"articles\",\"id\":\"%s\"}}".formatted(SeedData.API_GUIDE))
            .exchange(),
        400,
        "INVALID_PERSON_IDENTIFIER");
    var invalid =
        expectError(
            client
                .patch()
                .uri(author)
                .contentType(JSON_API_TYPE)
                .body("{\"data\":{\"type\":\"people\",\"id\":\"not-a-uuid\"}}")
                .exchange(),
            400,
            "INVALID_PERSON_IDENTIFIER");
    assertThat(invalid.at("/source/pointer").asString()).isEqualTo("/data");
    var missing =
        expectError(
            client
                .patch()
                .uri(author)
                .contentType(JSON_API_TYPE)
                .body(
                    "{\"data\":{\"type\":\"people\",\"id\":\"00000000-0000-4000-8000-000000000000\"}}")
                .exchange(),
            404,
            "PERSON_NOT_FOUND");
    assertThat(missing.at("/source/pointer").asString()).isEqualTo("/data");

    assertThat(ids(getJson("/people").path("data")))
        .containsExactly(
            SeedData.ADA.toString(), SeedData.GRACE.toString(), SeedData.URSULA.toString());
  }

  @Test
  void preservesErrorPrecedenceWhenTheArticleAndPersonIdAreInvalid() {
    String article = "/articles/00000000-0000-4000-8000-000000000000/relationships";
    String person =
        """
        {"type":"people","id":"not-a-uuid"}
        """
            .strip();
    client
        .patch()
        .uri(article + "/author")
        .contentType(JSON_API_TYPE)
        .body("{\"data\":" + person + "}")
        .exchange()
        .expectStatus()
        .isNotFound();

    String reviewers = "{\"data\":[" + person + "]}";
    for (var method : List.of(HttpMethod.PATCH, HttpMethod.POST)) {
      client
          .method(method)
          .uri(article + "/reviewers")
          .contentType(JSON_API_TYPE)
          .body(reviewers)
          .exchange()
          .expectStatus()
          .isNotFound();
    }

    expectError(
        client
            .method(HttpMethod.DELETE)
            .uri(article + "/reviewers")
            .contentType(JSON_API_TYPE)
            .body(reviewers)
            .exchange(),
        400,
        "INVALID_PERSON_IDENTIFIER");
  }
}
