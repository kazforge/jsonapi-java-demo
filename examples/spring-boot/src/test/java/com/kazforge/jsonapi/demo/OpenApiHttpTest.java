package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.dialect.Dialects;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Smoke checks that the generated OpenAPI document describes the app's real HTTP contract. */
class OpenApiHttpTest extends HttpIntegrationTest {
  private final SchemaRegistry schemaRegistry =
      SchemaRegistry.withDialect(Dialects.getDraft202012());

  @Test
  void documentsApplicationQueryAndAttributeMetadata() {
    var docs = apiDocs();
    var parameters = new HashMap<String, JsonNode>();
    for (var parameter : docs.at("/paths/~1articles/get/parameters")) {
      parameters.put(parameter.path("name").asString(), parameter.path("schema"));
    }
    assertThat(parameters)
        .containsOnlyKeys(
            "filter[status]",
            "page[number]",
            "page[size]",
            "fields[articles]",
            "fields[people]",
            "include",
            "sort");
    assertThat(parameters.get("filter[status]").path("enum"))
        .isEqualTo(jsonMapper.valueToTree(List.of("DRAFT", "PUBLISHED")));
    assertThat(parameters.get("page[size]").path("maximum").asInt()).isEqualTo(100);

    var schemas = docs.path("components").path("schemas");
    var createTitle =
        schemas.at(
            "/JsonApi.ArticleCreateRequest.Create.ServerId.Group-DefaultResource"
                + "/properties/attributes/properties/title");
    assertThat(createTitle.path("example").asString()).isEqualTo("Birds of the city");
    assertThat(createTitle.path("maxLength").asInt()).isEqualTo(200);
    var patchBody =
        schemas.at(
            "/JsonApi.ArticlePatchRequest.Patch.Group-DefaultResource"
                + "/properties/attributes/properties/body/description");
    assertThat(patchBody.asString())
        .isEqualTo("Send null to clear the text or omit it to keep the current text.");
    assertThat(
            schemas
                .at(
                    "/JsonApi.PersonResource.ResponseResource"
                        + "/properties/attributes/properties/name/example")
                .asString())
        .isEqualTo("Ada Lovelace");
  }

  @Test
  void documentsResourcePatchPathParameterAndPayloads() {
    var docs = apiDocs();
    var path = docs.at("/paths/~1articles~1{id}");
    var patch = path.path("patch");
    var pathParameters =
        Stream.concat(path.path("parameters").valueStream(), patch.path("parameters").valueStream())
            .filter(parameter -> parameter.path("in").asString().equals("path"))
            .toList();
    assertThat(pathParameters)
        .singleElement()
        .satisfies(
            parameter -> {
              assertThat(parameter.path("name").asString()).isEqualTo("id");
              assertThat(parameter.path("required").asBoolean()).isTrue();
              assertThat(parameter.at("/schema/type").asString()).isEqualTo("string");
            });

    String id = createArticle(draftDocument("OpenAPI patch"));
    String document = patchDocument(id, "\"attributes\":{\"title\":\"OpenAPI patch updated\"}");
    assertValid(
        docs,
        patch.at("/requestBody/content").path(JSON_API).path("schema"),
        jsonMapper.readTree(document));

    var updated =
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(document)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .returnResult();
    assertValid(
        docs, patch.at("/responses/200/content").path(JSON_API).path("schema"), json(updated));
  }

  @Test
  void validatesRealResponsesAndErrorsAgainstDocumentedSchemas() {
    var docs = apiDocs();
    var paths = docs.path("paths");

    var page =
        getJson("/articles?filter%5Bstatus%5D=PUBLISHED&page%5Bnumber%5D=2&page%5Bsize%5D=1");
    assertThat(page.at("/meta/total").asLong()).isEqualTo(2);
    assertValid(
        docs,
        paths.at("/~1articles/get/responses/200/content").path(JSON_API).path("schema"),
        page);

    var created = createArticleResponse(draftDocument("OpenAPI smoke"), "");
    assertValid(
        docs,
        paths.at("/~1articles/post/responses/2XX/content").path(JSON_API).path("schema"),
        created);

    var conflict =
        client
            .patch()
            .uri("/articles/{id}", SeedData.DRAFT_NOTES)
            .contentType(JSON_API_TYPE)
            .body(
                patchDocument(
                    SeedData.DRAFT_NOTES.toString(), "\"attributes\":{\"status\":\"PUBLISHED\"}"))
            .exchange()
            .expectStatus()
            .isEqualTo(409)
            .expectBody()
            .returnResult();
    assertThat(conflict.getResponseHeaders().getContentType()).isEqualTo(JSON_API_TYPE);
    var conflictBody = json(conflict);
    assertThat(conflictBody.at("/errors/0/code").asString()).isEqualTo("AUTHOR_REQUIRED");
    for (var pointer :
        List.of(
            "/~1articles/post/responses/409",
            "/~1articles~1{id}/patch/responses/409",
            "/~1articles~1{id}~1relationships~1author/patch/responses/409")) {
      var response = paths.at(pointer);
      assertThat(response.path("description").asString()).isEqualTo("Conflict");
      var content = response.path("content");
      assertThat(content.propertyNames()).containsExactly(JSON_API);
      var media = content.path(JSON_API);
      assertThat(media.path("schema").path("$ref").asString())
          .isEqualTo("#/components/schemas/JsonApi.ErrorDocument");
      assertThat(media.path("example")).isEqualTo(conflictBody);
      assertThat(media.has("examples")).isFalse();
    }
    assertValid(
        docs,
        paths.at("/~1articles~1{id}/patch/responses/409/content").path(JSON_API).path("schema"),
        conflictBody);
  }

  @Test
  void documentsBodylessNoContentAlongsideErrorResponses() {
    var docs = apiDocs();
    var paths = docs.path("paths");
    for (var pointer :
        List.of(
            "/~1articles~1{id}/delete/responses",
            "/~1articles~1{id}~1relationships~1author/patch/responses",
            "/~1articles~1{id}~1relationships~1reviewers/patch/responses",
            "/~1articles~1{id}~1relationships~1reviewers/post/responses",
            "/~1articles~1{id}~1relationships~1reviewers/delete/responses")) {
      var responses = paths.at(pointer);
      assertThat(responses.propertyNames()).contains("204").doesNotContain("200", "2XX");
      assertThat(responses.path("204").has("content")).isFalse();
      assertThat(
              responses
                  .path("400")
                  .path("content")
                  .path(JSON_API)
                  .path("schema")
                  .path("$ref")
                  .asString())
          .isEqualTo("#/components/schemas/JsonApi.ErrorDocument");
    }

    String id = createArticle(draftDocument("Relationship bodyless 204"));
    client
        .patch()
        .uri("/articles/{id}/relationships/author", id)
        .contentType(JSON_API_TYPE)
        .body("{\"data\":{\"type\":\"people\",\"id\":\"%s\"}}".formatted(SeedData.ADA))
        .exchange()
        .expectStatus()
        .isNoContent()
        .expectBody()
        .isEmpty();

    expectError(
        client
            .patch()
            .uri("/articles/{id}/relationships/author", SeedData.API_GUIDE)
            .contentType(JSON_API_TYPE)
            .body("{\"data\":null}")
            .exchange(),
        409,
        "AUTHOR_REQUIRED");
  }

  private JsonNode apiDocs() {
    return getJson("/v3/api-docs", APPLICATION_JSON);
  }

  private void assertValid(JsonNode docs, JsonNode schema, JsonNode document) {
    assertThat(schema.isObject()).isTrue();
    var root = jsonMapper.createObjectNode();
    root.putArray("allOf").add(schema);
    root.set("components", docs.path("components"));
    assertThat(schemaRegistry.getSchema(root).validate(document)).isEmpty();
  }
}
