package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class ArticlePatchHttpTest extends HttpIntegrationTest {
  @Test
  void updatesOnlyTheArticleWithMatchingIdentity() {
    String id = createArticle(draftDocument("Original title"));
    String otherId = createArticle(draftDocument("Other article"));
    var other = article(otherId).path("data");

    var response =
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(patchDocument(id, "\"attributes\":{\"title\":\"Updated title\"}"))
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .returnResult();

    assertThat(json(response).at("/data/id").asString()).isEqualTo(id);
    assertThat(article(id).at("/data/attributes/title").asString()).isEqualTo("Updated title");
    assertThat(article(otherId).path("data")).isEqualTo(other);
  }

  @Test
  void rejectsIdentityMismatchesWithoutChangingEitherArticle() {
    String id = SeedData.DRAFT_NOTES.toString();
    String otherId = SeedData.API_GUIDE.toString();
    var original = article(id).path("data");
    var other = article(otherId).path("data");
    String update = "\"attributes\":{\"title\":\"Wrong identity\"}";
    String wrongType =
        """
        {"data":{"type":"people","id":"%s",%s}}
        """
            .formatted(id, update);

    for (String document : List.of(patchDocument(otherId, update), wrongType)) {
      expectError(
          client
              .patch()
              .uri("/articles/{id}", id)
              .contentType(JSON_API_TYPE)
              .body(document)
              .exchange(),
          409,
          "ENDPOINT_IDENTITY_MISMATCH");
    }

    expectError(
        client
            .patch()
            .uri("/articles/{id}", id.toUpperCase(Locale.ROOT))
            .contentType(JSON_API_TYPE)
            .body(patchDocument(id, update))
            .exchange(),
        409,
        "ENDPOINT_IDENTITY_MISMATCH");

    assertThat(article(id).path("data")).isEqualTo(original);
    assertThat(article(otherId).path("data")).isEqualTo(other);
  }

  @Test
  void checksWireIdentityBeforeConvertingMalformedUuids() {
    String id = SeedData.DRAFT_NOTES.toString();
    String malformedId = "not-a-uuid";
    var original = article(id).path("data");
    String update = "\"attributes\":{\"title\":\"Malformed identity\"}";

    expectError(
        client
            .patch()
            .uri("/articles/{id}", malformedId)
            .contentType(JSON_API_TYPE)
            .body(patchDocument(id, update))
            .exchange(),
        409,
        "ENDPOINT_IDENTITY_MISMATCH");
    expectError(
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(patchDocument(malformedId, update))
            .exchange(),
        409,
        "ENDPOINT_IDENTITY_MISMATCH");
    expectError(
        client
            .patch()
            .uri("/articles/{id}", malformedId)
            .contentType(JSON_API_TYPE)
            .body(patchDocument(malformedId, update))
            .exchange(),
        400,
        "IDENTIFIER_CONVERSION_FAILED");

    assertThat(article(id).path("data")).isEqualTo(original);
  }

  @Test
  void keepsOmittedMembersAndClearsWithNullAndEmptyValues() {
    String id =
        createArticle(
            """
            {"data":{"type":"articles","attributes":{"title":"Original","body":"Body","status":"PUBLISHED"},
              "relationships":{"author":{"data":{"type":"people","id":"%s"}},
                "reviewers":{"data":[{"type":"people","id":"%s"}]}}}}
            """
                .formatted(SeedData.ADA, SeedData.GRACE));

    client
        .patch()
        .uri("/articles/{id}", id)
        .contentType(JSON_API_TYPE)
        .body(patchDocument(id, "\"attributes\":{\"title\":\"Renamed\"}"))
        .exchange()
        .expectStatus()
        .isOk();

    var renamed = article(id);
    assertThat(renamed.at("/data/attributes/title").asString()).isEqualTo("Renamed");
    assertThat(renamed.at("/data/attributes/status").asString()).isEqualTo("PUBLISHED");
    assertThat(renamed.at("/data/attributes/body").asString()).isEqualTo("Body");
    assertThat(renamed.at("/data/relationships/author/data/id").asString())
        .isEqualTo(SeedData.ADA.toString());
    assertThat(ids(renamed.at("/data/relationships/reviewers/data")))
        .containsExactly(SeedData.GRACE.toString());

    String clear =
        """
        "attributes":{"body":null,"status":"DRAFT"},
        "relationships":{"author":{"data":null},"reviewers":{"data":[]}}
        """;
    client
        .patch()
        .uri("/articles/{id}", id)
        .contentType(JSON_API_TYPE)
        .body(patchDocument(id, clear))
        .exchange()
        .expectStatus()
        .isOk();

    var cleared = article(id);
    assertThat(cleared.at("/data/attributes/title").asString()).isEqualTo("Renamed");
    assertThat(cleared.at("/data/attributes/status").asString()).isEqualTo("DRAFT");
    assertThat(cleared.at("/data/attributes/body").isNull()).isTrue();
    assertThat(cleared.at("/data/relationships/author/data").isNull()).isTrue();
    var reviewers = cleared.at("/data/relationships/reviewers/data");
    assertThat(reviewers.isArray()).isTrue();
    assertThat(reviewers.isEmpty()).isTrue();
  }

  @Test
  void rejectsInvalidPatchesWithoutChangingStoredState() {
    String id = SeedData.DRAFT_NOTES.toString();
    var original = article(id).path("data");

    var nullTitle =
        expectError(
            client
                .patch()
                .uri("/articles/{id}", id)
                .contentType(JSON_API_TYPE)
                .body(patchDocument(id, "\"attributes\":{\"title\":null}"))
                .exchange(),
            400,
            "UNSUPPORTED_ATTRIBUTE_VALUE");
    assertThat(nullTitle.at("/source/pointer").asString()).isEqualTo("/data/attributes/title");

    var nullStatus =
        expectError(
            client
                .patch()
                .uri("/articles/{id}", id)
                .contentType(JSON_API_TYPE)
                .body(patchDocument(id, "\"attributes\":{\"status\":null}"))
                .exchange(),
            400,
            "UNSUPPORTED_ATTRIBUTE_VALUE");
    assertThat(nullStatus.at("/source/pointer").asString()).isEqualTo("/data/attributes/status");

    var blankTitle =
        expectError(
            client
                .patch()
                .uri("/articles/{id}", id)
                .contentType(JSON_API_TYPE)
                .body(patchDocument(id, "\"attributes\":{\"title\":\" \u2003\"}"))
                .exchange(),
            400,
            "INVALID_FIELD");
    assertThat(blankTitle.at("/source/pointer").asString()).isEqualTo("/data/attributes/title");

    String missingReviewer =
        """
        "relationships":{"reviewers":{"data":[{"type":"people","id":"%s"},
          {"type":"people","id":"00000000-0000-4000-8000-000000000000"}]}}
        """
            .formatted(SeedData.GRACE);
    var error =
        expectError(
            client
                .patch()
                .uri("/articles/{id}", id)
                .contentType(JSON_API_TYPE)
                .body(patchDocument(id, missingReviewer))
                .exchange(),
            404,
            "PERSON_NOT_FOUND");
    assertThat(error.at("/source/pointer").asString())
        .isEqualTo("/data/relationships/reviewers/data");
    assertThat(article(id).path("data")).isEqualTo(original);
  }

  @Test
  void rejectsClientAssignedIds() {
    var error =
        expectError(
            client
                .post()
                .uri("/articles")
                .contentType(JSON_API_TYPE)
                .body(
                    """
                    {"data":{"type":"articles","id":"client-chosen","attributes":{"title":"Client ID"}}}
                    """)
                .exchange(),
            403,
            "CLIENT_GENERATED_ID_NOT_ALLOWED");
    assertThat(error.at("/source/pointer").asString()).isEqualTo("/data/id");
  }
}
