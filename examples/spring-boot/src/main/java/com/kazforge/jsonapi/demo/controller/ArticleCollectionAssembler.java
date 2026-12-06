package com.kazforge.jsonapi.demo.controller;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.kazforge.jsonapi.core.model.Link;
import com.kazforge.jsonapi.core.model.Links;
import com.kazforge.jsonapi.core.model.Meta;
import com.kazforge.jsonapi.demo.dto.ArticleResource;
import com.kazforge.jsonapi.spring.webmvc.document.JsonApiResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/** Builds the article collection envelope: pagination links and total metadata. */
@Component
public class ArticleCollectionAssembler {
  private static final int FIRST_PAGE_NUMBER = 1;
  private static final String PAGE_NUMBER = "page[number]";
  private static final String PAGE_SIZE = "page[size]";

  public JsonApiResponse<List<ArticleResource>> assemble(
      Page<ArticleResource> page, String requestPath, Map<String, String[]> parameters) {
    var collectionUri = collectionUri(requestPath, parameters);
    return JsonApiResponse.of(page.getContent())
        .withMeta(Meta.of(Map.of("total", page.getTotalElements())))
        .withLinks(paginationLinks(page, collectionUri));
  }

  private static Links paginationLinks(Page<?> page, UriComponentsBuilder collectionUri) {
    int currentPageNumber = FIRST_PAGE_NUMBER + page.getNumber();
    int lastPageNumber = Math.max(FIRST_PAGE_NUMBER, page.getTotalPages());
    int pageSize = page.getSize();

    Map<String, Link> links = new LinkedHashMap<>();
    links.put("self", pageLink(collectionUri, currentPageNumber, pageSize));
    links.put("first", pageLink(collectionUri, FIRST_PAGE_NUMBER, pageSize));
    links.put("last", pageLink(collectionUri, lastPageNumber, pageSize));
    if (page.hasPrevious()) {
      // A request beyond the end links back to the last available page.
      int previousPageNumber = Math.min(currentPageNumber - 1, lastPageNumber);
      links.put("prev", pageLink(collectionUri, previousPageNumber, pageSize));
    }
    if (page.hasNext()) {
      links.put("next", pageLink(collectionUri, currentPageNumber + 1, pageSize));
    }
    return Links.ofLinks(links);
  }

  private static UriComponentsBuilder collectionUri(
      String requestPath, Map<String, String[]> parameters) {
    var uri = UriComponentsBuilder.fromPath(requestPath);
    for (var parameter : parameters.entrySet()) {
      String name = parameter.getKey();
      if (PAGE_NUMBER.equals(name) || PAGE_SIZE.equals(name)) {
        continue;
      }
      String encodedName = UriUtils.encode(name, UTF_8);
      for (String value : parameter.getValue()) {
        uri.queryParam(encodedName, UriUtils.encode(value, UTF_8));
      }
    }
    return uri;
  }

  private static Link pageLink(UriComponentsBuilder collectionUri, int number, int size) {
    var uri =
        collectionUri
            .cloneBuilder()
            .queryParam(UriUtils.encode(PAGE_NUMBER, UTF_8), number)
            .queryParam(UriUtils.encode(PAGE_SIZE, UTF_8), size);
    return new Link.StringLink(uri.build(true).toUriString());
  }
}
