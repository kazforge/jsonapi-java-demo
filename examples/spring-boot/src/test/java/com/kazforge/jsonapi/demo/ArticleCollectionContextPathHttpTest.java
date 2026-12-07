package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "server.servlet.context-path=/publishing")
class ArticleCollectionContextPathHttpTest extends HttpIntegrationTest {
  @Test
  void followsCreatedArticleLocationUnderTheServletContextPath() {
    var created =
        client
            .post()
            .uri("/publishing/articles?include=author")
            .contentType(JSON_API_TYPE)
            .body(draftDocument("Context path"))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody()
            .returnResult();
    String id = json(created).at("/data/id").asString();
    try {
      String location = created.getResponseHeaders().getFirst("Location");
      assertThat(location).isEqualTo("/publishing/articles/" + id);
      assertThat(getJson(location).at("/data/id").asString()).isEqualTo(id);
    } finally {
      client.delete().uri("/publishing/articles/{id}", id).exchange().expectStatus().isNoContent();
    }
  }

  @Test
  void followsEncodedPageLinksUnderTheServletContextPath() {
    var first = getJson("/publishing/articles?page%5Bsize%5D=1&include=author,reviewers");
    String collection = "/publishing/articles?include=author%2Creviewers&page%5Bnumber%5D=";
    assertThat(first.at("/links/self").asString()).isEqualTo(collection + "1&page%5Bsize%5D=1");
    String next = first.at("/links/next").asString();
    assertThat(next).isEqualTo(collection + "2&page%5Bsize%5D=1");
    assertThat(getJson(next).at("/links/self").asString()).isEqualTo(next);
  }
}
