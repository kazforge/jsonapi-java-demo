package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ArticleLifecycleHttpTest extends HttpIntegrationTest {
  @Test
  void persistsAnArticleAcrossCreateReadPatchAndDeleteRequests() {
    String id =
        createArticle(
            """
            {"data":{"type":"articles","attributes":{"title":"Database-backed draft","body":"Keep me"},
              "relationships":{"author":{"data":{"type":"people","id":"%s"}},
                "reviewers":{"data":[{"type":"people","id":"%s"}]}}}}
            """
                .formatted(SeedData.ADA, SeedData.GRACE),
            "?include=author");

    assertThat(UUID.fromString(id)).isNotNull();
    var created = article(id);
    assertThat(created.at("/data/id").stringValue()).isEqualTo(id);
    assertThat(created.at("/data/attributes/title").asString()).isEqualTo("Database-backed draft");
    assertThat(created.at("/data/attributes/status").asString()).isEqualTo("DRAFT");
    var author = created.at("/data/relationships/author/data");
    assertThat(author.propertyNames()).containsExactlyInAnyOrder("type", "id");
    assertThat(author.path("id").asString()).isEqualTo(SeedData.ADA.toString());
    var reviewers = created.at("/data/relationships/reviewers/data");
    assertThat(ids(reviewers)).containsExactly(SeedData.GRACE.toString());
    assertThat(reviewers.get(0).propertyNames()).containsExactlyInAnyOrder("type", "id");
    assertThat(created.has("included")).isFalse();

    var compound = getJson("/articles/" + id + "?include=author,reviewers");
    assertThat(ids(compound.at("/included")))
        .containsExactlyInAnyOrder(SeedData.ADA.toString(), SeedData.GRACE.toString());
    assertThat(compound.at("/included/0/attributes/name").isString()).isTrue();

    String publish =
        """
        "attributes":{"title":"Published draft","status":"PUBLISHED"},
        "relationships":{"author":{"data":{"type":"people","id":"%s"}}}
        """
            .formatted(SeedData.GRACE);
    client
        .patch()
        .uri("/articles/{id}", id)
        .contentType(JSON_API_TYPE)
        .body(patchDocument(id, publish))
        .exchange()
        .expectStatus()
        .isOk();

    var published = article(id);
    assertThat(published.at("/data/attributes/title").asString()).isEqualTo("Published draft");
    assertThat(published.at("/data/attributes/status").asString()).isEqualTo("PUBLISHED");
    assertThat(published.at("/data/attributes/body").asString()).isEqualTo("Keep me");
    assertThat(published.at("/data/relationships/author/data/id").asString())
        .isEqualTo(SeedData.GRACE.toString());

    client
        .patch()
        .uri("/articles/{id}", id)
        .contentType(JSON_API_TYPE)
        .body(
            patchDocument(
                id,
                """
                "attributes":{"body":"Revised body","status":"DRAFT"},
                "relationships":{"author":{"data":null},
                  "reviewers":{"data":[{"type":"people","id":"%s"}]}}
                """
                    .formatted(SeedData.URSULA)))
        .exchange()
        .expectStatus()
        .isOk();

    var revised = article(id);
    assertThat(revised.at("/data/attributes/body").asString()).isEqualTo("Revised body");
    assertThat(revised.at("/data/relationships/author/data").isNull()).isTrue();
    assertThat(ids(revised.at("/data/relationships/reviewers/data")))
        .containsExactly(SeedData.URSULA.toString());

    client.delete().uri("/articles/{id}", id).exchange().expectStatus().isNoContent();
    client
        .get()
        .uri("/articles/{id}", id)
        .exchange()
        .expectStatus()
        .isNotFound()
        .expectHeader()
        .contentType(JSON_API_TYPE)
        .expectBody()
        .jsonPath("$.errors[0].status")
        .isEqualTo("404")
        .jsonPath("$.errors[0].code")
        .doesNotHaveJsonPath();

    assertThat(getJson("/people/" + SeedData.URSULA).at("/data/attributes/name").asString())
        .isEqualTo("Ursula K. Le Guin");
  }

  @Test
  void requiresAnAuthorOnlyForPublishedArticles() {
    long totalBefore = getJson("/articles").at("/meta/total").asLong();
    expectError(
        client
            .post()
            .uri("/articles")
            .contentType(JSON_API_TYPE)
            .body(
                """
                {"data":{"type":"articles","attributes":{"title":"No author","status":"PUBLISHED"}}}
                """)
            .exchange(),
        409,
        "AUTHOR_REQUIRED");
    assertThat(getJson("/articles").at("/meta/total").asLong()).isEqualTo(totalBefore);

    String id = createArticle(draftDocument("Ready to publish"));
    expectError(
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(
                patchDocument(
                    id,
                    """
                    "attributes":{"status":"PUBLISHED"}
                    """))
            .exchange(),
        409,
        "AUTHOR_REQUIRED");
    assertThat(article(id).at("/data/attributes/status").asString()).isEqualTo("DRAFT");

    client
        .patch()
        .uri("/articles/{id}", id)
        .contentType(JSON_API_TYPE)
        .body(
            patchDocument(
                id,
                """
                "attributes":{"status":"PUBLISHED"},
                "relationships":{"author":{"data":{"type":"people","id":"%s"}}}
                """
                    .formatted(SeedData.ADA)))
        .exchange()
        .expectStatus()
        .isOk();

    String authorLink = "/articles/" + id + "/relationships/author";
    expectError(
        client
            .patch()
            .uri(authorLink)
            .contentType(JSON_API_TYPE)
            .body("{\"data\":null}")
            .exchange(),
        409,
        "AUTHOR_REQUIRED");
    assertThat(getJson(authorLink).at("/data/id").asString()).isEqualTo(SeedData.ADA.toString());
  }
}
