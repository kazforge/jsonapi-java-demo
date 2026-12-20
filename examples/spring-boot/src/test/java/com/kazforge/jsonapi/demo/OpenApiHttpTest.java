package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.dialect.Dialects;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OpenApiHttpTest extends HttpIntegrationTest {
  private final SchemaRegistry schemas = SchemaRegistry.withDialect(Dialects.getDraft202012());

  @Test
  void documentsTheArticleQuery() {
    var get = getJson("/v3/api-docs", APPLICATION_JSON).at("/paths/~1articles/get");
    var parameters = new HashMap<String, JsonNode>();
    for (var parameter : get.path("parameters")) {
      assertThat(parameter.path("in").asString()).isEqualTo("query");
      parameters.put(parameter.path("name").asString(), parameter.path("schema"));
    }
    assertThat(parameters).containsOnlyKeys("filter[status]", "page[number]", "page[size]");
    assertThat(parameters.get("filter[status]").path("enum"))
        .isEqualTo(jsonMapper.valueToTree(List.of("DRAFT", "PUBLISHED")));
    assertThat(parameters.get("page[number]").path("minimum").asInt()).isOne();
    assertThat(parameters.get("page[size]").path("minimum").asInt()).isOne();
    assertThat(parameters.get("page[size]").path("maximum").asInt()).isEqualTo(100);

    var list =
        getJson("/articles?filter%5Bstatus%5D=PUBLISHED&page%5Bnumber%5D=2&page%5Bsize%5D=1");
    validate(get.at("/responses/200"), list);
    assertThat(list.path("data").size()).isOne();
    assertThat(list.at("/data/0/attributes/status").asString()).isEqualTo("PUBLISHED");
    assertThat(list.at("/meta/total").asInt()).isEqualTo(2);
    assertThat(list.path("links").has("prev")).isTrue();
  }

  @Test
  void documentsPublicationConflictsWithoutDocumentExamples() {
    var spec = getJson("/v3/api-docs", APPLICATION_JSON);
    assertThat(spec.path("components").has("examples")).isFalse();
    var paths = spec.path("paths");
    for (var content : paths.findValues("content")) {
      var media = content.path(JSON_API);
      assertThat(media.has("example") || media.has("examples")).isFalse();
    }
    for (var operation :
        List.of(
            "/~1articles/post",
            "/~1articles~1{id}/patch",
            "/~1articles~1{id}~1relationships~1author/patch")) {
      var conflict = paths.at(operation + "/responses/409");
      assertThat(conflict.path("description").asString()).isEqualTo("Conflict");
      assertThat(conflict.path("content").path(JSON_API).at("/schema/$ref").asString())
          .isEqualTo("#/components/schemas/JsonApi.ErrorDocument");
    }
  }

  @Test
  void documentsArticleAttributesForReadsAndWrites() {
    var paths = getJson("/v3/api-docs", APPLICATION_JSON).path("paths");
    for (var operation :
        List.of(
            "/~1articles~1{id}/get/responses/200",
            "/~1articles/post/requestBody",
            "/~1articles~1{id}/patch/requestBody")) {
      var attributes =
          paths
              .at(operation)
              .path("content")
              .path(JSON_API)
              .at("/schema/properties/data/properties/attributes/properties");
      for (var field : List.of("title", "body", "status")) {
        var attribute = attributes.path(field);
        var example = attribute.findValue("example");
        assertThat(attribute.findValue("description").asString()).isNotBlank();
        assertThat(example.asString()).isNotBlank();
        assertThat(schemas.getSchema(attribute).validate(example)).isEmpty();
      }
    }
  }

  @Test
  void documentsArticleExchangesAndLeavesOrdinaryMvcAlone() {
    var spec = getJson("/v3/api-docs", APPLICATION_JSON);
    assertThat(spec.path("openapi").asString()).startsWith("3.1.");
    var articles = spec.at("/paths/~1articles");

    assertThat(articles.at("/post/tags/0").asString()).isEqualTo("Articles");
    assertThat(spec.at("/paths/~1articles~1{id}~1relationships~1author/get/tags/0").asString())
        .isEqualTo("Articles");
    assertThat(spec.at("/paths/~1people/get/tags/0").asString()).isEqualTo("People");

    var create = articles.at("/post/requestBody");
    var document =
        """
        {"data":{"type":"articles","attributes":{"title":"A publishing walkthrough","body":"First draft"}}}
        """;
    validate(create, jsonMapper.readTree(document));
    var created = createArticleResponse(document, "");
    validate(articles.at("/post/responses/2XX"), created);

    var patch = spec.at("/paths/~1articles~1{id}/patch");
    var id = created.at("/data/id").asString();
    var update = patchDocument(id, "\"attributes\":{\"body\":null}");
    validate(patch.path("requestBody"), jsonMapper.readTree(update));
    var result =
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(update)
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody()
            .returnResult();
    assertThat(result.getResponseHeaders().getContentType()).isEqualTo(JSON_API_TYPE);
    var updated = json(result);
    validate(patch.at("/responses/200"), updated);
    assertThat(updated.at("/data/attributes/title").asString())
        .isEqualTo("A publishing walkthrough");
    assertThat(updated.at("/data/attributes/body").isNull()).isTrue();

    var denied =
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(patchDocument(id, "\"attributes\":{\"status\":\"PUBLISHED\"}"))
            .exchange();
    var error = expectError(denied, 409, "AUTHOR_REQUIRED");
    assertThat(error.path("title").asString()).isEqualTo("A published article requires an author");

    var responses = spec.at("/paths/~1articles~1{id}/delete/responses");
    assertThat(responses.propertyNames()).contains("204").doesNotContain("200", "2XX");
    assertThat(responses.path("204").has("content")).isFalse();
    client
        .delete()
        .uri("/articles/{id}", id)
        .exchange()
        .expectStatus()
        .isNoContent()
        .expectBody()
        .isEmpty();

    var ordinary = spec.at("/paths/~1ordinary~1{id}/get/responses/200/content");
    assertThat(ordinary.isObject()).isTrue();
    assertThat(ordinary.has(JSON_API)).isFalse();
    assertThat(getJson("/ordinary/" + id, APPLICATION_JSON).propertyNames()).containsExactly("id");
  }

  @Test
  void documentsTheSeededPerson() {
    var spec = getJson("/v3/api-docs", APPLICATION_JSON);
    var response = spec.at("/paths/~1people~1{id}/get/responses/200");
    var media = response.path("content").path(JSON_API);
    var person = getJson("/people/" + SeedData.ADA);
    validate(response, person);
    assertThat(person.at("/data/attributes/name").asString()).isEqualTo("Ada Lovelace");
    var name = media.at("/schema/properties/data/properties/attributes/properties/name");
    assertThat(name.path("example")).isEqualTo(person.at("/data/attributes/name"));
  }

  private void validate(JsonNode contentOwner, JsonNode document) {
    var schema = contentOwner.path("content").path(JSON_API).path("schema");
    assertThat(schema.at("/properties/data").isObject()).as("JSON:API data schema").isTrue();
    assertThat(schemas.getSchema(schema).validate(document)).isEmpty();
  }
}
