package com.kazforge.jsonapi.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.kazforge.jsonapi.core.model.Link;
import com.kazforge.jsonapi.demo.controller.ArticleCollectionAssembler;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

class ArticleCollectionAssemblerTest {
  @Test
  void retainsEveryDecodedValueInOrderAndEncodesItOnce() {
    var response =
        new ArticleCollectionAssembler()
            .assemble(
                Page.empty(PageRequest.of(0, 10)),
                "/articles",
                Map.of("filter[tag]", new String[] {"A+B", "café & tea", ""}));

    assertThat(response.envelope().links().links().get("self"))
        .isEqualTo(
            new Link.StringLink(
                "/articles?filter%5Btag%5D=A%2BB&filter%5Btag%5D=caf%C3%A9%20%26%20tea"
                    + "&filter%5Btag%5D=&page%5Bnumber%5D=1&page%5Bsize%5D=10"));
  }

  @Test
  void usesTheFirstPageForAnEmptyCollection() {
    var response =
        new ArticleCollectionAssembler()
            .assemble(Page.empty(PageRequest.of(0, 10)), "/articles", Map.of());
    var firstPage = new Link.StringLink("/articles?page%5Bnumber%5D=1&page%5Bsize%5D=10");

    assertThat(response.envelope().links().links())
        .isEqualTo(Map.of("self", firstPage, "first", firstPage, "last", firstPage));
  }
}
