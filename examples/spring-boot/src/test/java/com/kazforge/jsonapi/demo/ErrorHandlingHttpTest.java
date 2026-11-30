package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ErrorHandlingHttpTest extends HttpIntegrationTest {
  @Test
  void rejectsMalformedArticleId() {
    String rejected = "private-not-a-uuid";
    var error =
        expectError(
            client.get().uri("/articles/{id}", rejected).exchange(), 400, "INVALID_ARGUMENT");
    assertThat(error.has("source")).isFalse();
    assertThat(error.toString()).doesNotContain(rejected);
  }

  @Test
  void returnsSafeQueryErrors() {
    var filter =
        expectError(
            client.get().uri(URI.create("/articles?filter%5Bstatus%5D=secret-value")).exchange(),
            400,
            "INVALID_QUERY_PARAMETER");
    assertThat(filter.at("/source/parameter").asString()).isEqualTo("filter[status]");
    assertThat(filter.toString()).doesNotContain("secret-value");

    var size =
        expectError(
            client.get().uri(URI.create("/articles?page%5Bsize%5D=101")).exchange(),
            400,
            "INVALID_QUERY_PARAMETER");
    assertThat(size.at("/source/parameter").asString()).isEqualTo("page[size]");

    var number =
        expectError(
            client.get().uri(URI.create("/articles?page%5Bnumber%5D=0")).exchange(),
            400,
            "INVALID_QUERY_PARAMETER");
    assertThat(number.at("/source/parameter").asString()).isEqualTo("page[number]");

    var sort =
        expectError(
            client.get().uri(URI.create("/articles?sort=secret-value")).exchange(),
            400,
            "UNSUPPORTED_SORT_FIELD");
    assertThat(sort.at("/source/parameter").asString()).isEqualTo("sort");
    assertThat(sort.toString()).doesNotContain("secret-value");

    expectError(
        client.get().uri(URI.create("/articles?filter%5Bother%5D=secret-value")).exchange(),
        400,
        "UNSUPPORTED_QUERY_PARAMETER");
    expectError(
        client.get().uri(URI.create("/articles?include=unknown")).exchange(),
        400,
        "DISALLOWED_INCLUDE_PATH");
    expectError(
        client
            .get()
            .uri(
                URI.create(
                    "/articles/" + SeedData.API_GUIDE + "/relationships/reviewers?include=author"))
            .exchange(),
        400,
        "DISALLOWED_INCLUDE_PATH");
  }

  @Test
  void returnsSafeDocumentValidationErrors() {
    expectError(
        client
            .post()
            .uri("/articles")
            .contentType(JSON_API_TYPE)
            .body("{\"data\":bad-json")
            .exchange(),
        400,
        "MALFORMED_JSON");
    expectError(
        client
            .post()
            .uri("/articles")
            .contentType(JSON_API_TYPE)
            .body("{\"data\":{\"type\":\"articles\",\"attributes\":{}}}")
            .exchange(),
        400,
        "INVALID_FIELD");

    var blank =
        expectError(
            client
                .post()
                .uri("/articles")
                .contentType(JSON_API_TYPE)
                .body(draftDocument("   "))
                .exchange(),
            400,
            "INVALID_FIELD");
    assertThat(blank.at("/source/pointer").asString()).isEqualTo("/data/attributes/title");

    long totalBefore = getJson("/articles").at("/meta/total").asLong();
    expectError(
        client
            .post()
            .uri(URI.create("/articles?include=author.unknown"))
            .contentType(JSON_API_TYPE)
            .body(draftDocument("Must not be created"))
            .exchange(),
        400,
        "DISALLOWED_INCLUDE_PATH");
    assertThat(getJson("/articles").at("/meta/total").asLong()).isEqualTo(totalBefore);
  }

  @Test
  void enforcesJsonApiMediaTypes() {
    expectError(
        client.get().uri("/articles").accept(MediaType.APPLICATION_JSON).exchange(),
        406,
        "NOT_ACCEPTABLE");
    expectError(
        client
            .post()
            .uri("/articles")
            .contentType(MediaType.APPLICATION_JSON)
            .body(draftDocument("Wrong media type"))
            .exchange(),
        415,
        "UNSUPPORTED_MEDIA_TYPE");
  }

  @Test
  void leavesOrdinaryMvcConversionErrorsAlone() {
    client
        .get()
        .uri("/ordinary/not-a-uuid")
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isBadRequest()
        .expectHeader()
        .contentType(MediaType.APPLICATION_JSON)
        .expectBody()
        .jsonPath("$.errors")
        .doesNotHaveJsonPath();
  }
}
