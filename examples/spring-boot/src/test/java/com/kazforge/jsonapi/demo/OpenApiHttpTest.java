package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.dialect.Dialects;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Validates the generated OpenAPI schemas against the documents the app really exchanges. */
class OpenApiHttpTest extends HttpIntegrationTest {
  private final SchemaRegistry schemas = SchemaRegistry.withDialect(Dialects.getDraft202012());

  @Test
  void documentsTheArticleQuery() {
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

    var page =
        getJson("/articles?filter%5Bstatus%5D=PUBLISHED&page%5Bnumber%5D=2&page%5Bsize%5D=1");
    validate(docs, docs.at("/paths/~1articles/get/responses/200"), page);
    assertThat(page.at("/data/0/attributes/status").asString()).isEqualTo("PUBLISHED");
  }

  @Test
  void describesAttributesOnReadsAndWrites() {
    var docs = apiDocs();
    for (var operation :
        List.of(
            "/~1articles~1{id}/get/responses/200",
            "/~1articles/post/requestBody",
            "/~1articles~1{id}/patch/requestBody")) {
      var attributes = attributes(docs, docs.at("/paths" + operation));
      for (var field : List.of("title", "body", "status")) {
        // A nullable attribute wraps its description and example in anyOf.
        var attribute = attributes.path(field);
        assertThat(attribute.findValue("description").asString()).isNotBlank();
        assertThat(attribute.findValue("example").asString()).isNotBlank();
      }
    }
    assertThat(
            attributes(docs, docs.at("/paths/~1people~1{id}/get/responses/200"))
                .at("/name/example")
                .asString())
        .isEqualTo("Ada Lovelace");
  }

  @Test
  void documentsArticleWrites() {
    var docs = apiDocs();
    var paths = docs.path("paths");
    var create = paths.at("/~1articles/post");
    var document = draftDocument("A publishing walkthrough");
    validate(docs, create.path("requestBody"), jsonMapper.readTree(document));
    var created = createArticleResponse(document, "");
    validate(docs, create.at("/responses/2XX"), created);

    var patch = paths.at("/~1articles~1{id}/patch");
    String id = created.at("/data/id").asString();
    var update = patchDocument(id, "\"attributes\":{\"body\":null}");
    validate(docs, patch.path("requestBody"), jsonMapper.readTree(update));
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
    validate(docs, patch.at("/responses/200"), updated);
    assertThat(updated.at("/data/attributes/body").isNull()).isTrue();

    // Publishing without an author is declared as a conflict.
    var denied =
        client
            .patch()
            .uri("/articles/{id}", id)
            .contentType(JSON_API_TYPE)
            .body(patchDocument(id, "\"attributes\":{\"status\":\"PUBLISHED\"}"))
            .exchange()
            .expectStatus()
            .isEqualTo(409)
            .expectBody()
            .returnResult();
    var conflict = json(denied);
    assertThat(conflict.at("/errors/0/code").asString()).isEqualTo("AUTHOR_REQUIRED");
    assertThat(patch.at("/responses/409/content").path(JSON_API).at("/schema/$ref").asString())
        .isEqualTo("#/components/schemas/JsonApi.ErrorDocument");
    assertValid(docs, docs.at("/components/schemas/JsonApi.ErrorDocument"), conflict);

    // A void handler with @ResponseStatus(NO_CONTENT) documents an empty 204.
    var responses = paths.at("/~1articles~1{id}/delete/responses");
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
  }

  @Test
  void groupsOperationsByTagAndLeavesOrdinaryMvcAlone() {
    var docs = apiDocs();
    var paths = docs.path("paths");
    assertThat(paths.at("/~1articles/post/tags/0").asString()).isEqualTo("Articles");
    assertThat(paths.at("/~1articles~1{id}~1relationships~1author/get/tags/0").asString())
        .isEqualTo("Articles");
    assertThat(paths.at("/~1people/get/tags/0").asString()).isEqualTo("People");

    var person = getJson("/people/" + SeedData.ADA);
    validate(docs, paths.at("/~1people~1{id}/get/responses/200"), person);

    var content = paths.at("/~1ordinary~1{id}/get/responses/200/content");
    assertThat(content.has(JSON_API)).isFalse();
    assertThat(getJson("/ordinary/" + SeedData.ADA, APPLICATION_JSON).propertyNames())
        .containsExactly("id");
  }

  private JsonNode apiDocs() {
    return getJson("/v3/api-docs", APPLICATION_JSON);
  }

  private static JsonNode resolve(JsonNode docs, JsonNode node) {
    while (node.path("$ref").isString()) {
      node = docs.at(node.path("$ref").asString().substring(1));
    }
    return node;
  }

  private static JsonNode attributes(JsonNode docs, JsonNode contentOwner) {
    var schema = resolve(docs, contentOwner.path("content").path(JSON_API).path("schema"));
    var data = resolve(docs, schema.path("properties").path("data"));
    return resolve(docs, data.path("properties").path("attributes")).path("properties");
  }

  private void validate(JsonNode docs, JsonNode contentOwner, JsonNode document) {
    var schema = contentOwner.path("content").path(JSON_API).path("schema");
    assertThat(resolve(docs, schema).at("/properties/data").isObject())
        .as("JSON:API data schema")
        .isTrue();
    assertValid(docs, schema, document);
  }

  private void assertValid(JsonNode docs, JsonNode schema, JsonNode document) {
    var root = jsonMapper.createObjectNode();
    root.putArray("allOf").add(schema);
    root.set("components", docs.path("components"));
    assertThat(schemas.getSchema(root).validate(document)).isEmpty();
  }
}
