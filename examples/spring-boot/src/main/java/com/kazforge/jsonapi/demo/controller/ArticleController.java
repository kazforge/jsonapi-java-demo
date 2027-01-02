package com.kazforge.jsonapi.demo.controller;

import com.kazforge.jsonapi.api.JsonApi;
import com.kazforge.jsonapi.demo.dto.ArticleCreateRequest;
import com.kazforge.jsonapi.demo.dto.ArticlePatchRequest;
import com.kazforge.jsonapi.demo.dto.ArticleQuery;
import com.kazforge.jsonapi.demo.dto.ArticleResource;
import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.service.ArticleReader;
import com.kazforge.jsonapi.demo.service.ArticleService;
import com.kazforge.jsonapi.spring.webmvc.JsonApiEndpoint;
import com.kazforge.jsonapi.spring.webmvc.JsonApiPatchTarget;
import com.kazforge.jsonapi.spring.webmvc.document.JsonApiNullableResponse;
import com.kazforge.jsonapi.spring.webmvc.document.JsonApiResponse;
import com.kazforge.jsonapi.spring.webmvc.request.JsonApiQueryParams;
import com.kazforge.jsonapi.spring.webmvc.request.JsonApiRequestContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@Tag(name = "Articles", description = "Write articles and manage their authors and reviewers.")
@RestController
@RequestMapping("/articles")
@JsonApiEndpoint
public class ArticleController {
  static final String PUBLICATION_CONFLICT_EXAMPLE =
      """
      {"errors":[{"status":"409","code":"AUTHOR_REQUIRED","title":"A published article requires an author"}]}
      """;

  private final ArticleService articleService;
  private final ArticleReader articleReader;
  private final ArticleCollectionAssembler collectionAssembler;

  public ArticleController(
      ArticleService articleService,
      ArticleReader articleReader,
      ArticleCollectionAssembler collectionAssembler) {
    this.articleService = articleService;
    this.articleReader = articleReader;
    this.collectionAssembler = collectionAssembler;
  }

  @Operation(summary = "Filter and page through articles")
  @GetMapping
  public JsonApiResponse<List<ArticleResource>> search(
      @Valid @JsonApiQueryParams ArticleQuery query, HttpServletRequest request) {
    return collectionAssembler.assemble(
        articleReader.search(query), request.getRequestURI(), request.getParameterMap());
  }

  @Operation(summary = "Create an article")
  @ApiResponse(
      responseCode = "409",
      description = "Conflict",
      content =
          @Content(
              mediaType = JsonApi.MEDIA_TYPE,
              examples = @ExampleObject(value = PUBLICATION_CONFLICT_EXAMPLE)))
  @PostMapping
  @JsonApiEndpoint(allowClientGeneratedIds = false)
  public ResponseEntity<ArticleResource> create(
      @Valid @RequestBody ArticleCreateRequest request,
      JsonApiRequestContext context,
      HttpServletRequest httpRequest) {
    ArticleResource article = articleService.create(request, context.representationSelection());
    URI location =
        UriComponentsBuilder.fromPath(httpRequest.getRequestURI())
            .pathSegment(article.id().toString())
            .build(true)
            .toUri();
    return ResponseEntity.created(location).body(article);
  }

  @Operation(summary = "Get an article")
  @GetMapping("/{id}")
  public ArticleResource get(@PathVariable("id") UUID id, JsonApiRequestContext context) {
    return articleReader.get(id, context.representationSelection());
  }

  @Operation(summary = "Update selected article fields")
  @ApiResponse(
      responseCode = "409",
      description = "Conflict",
      content =
          @Content(
              mediaType = JsonApi.MEDIA_TYPE,
              examples = @ExampleObject(value = PUBLICATION_CONFLICT_EXAMPLE)))
  @PatchMapping("/{id}")
  @JsonApiPatchTarget(ArticleResource.TYPE)
  public ArticleResource update(
      @Valid @RequestBody ArticlePatchRequest request, JsonApiRequestContext context) {
    return articleService.update(request, context.representationSelection());
  }

  @Operation(summary = "Delete an article")
  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable("id") UUID id) {
    articleService.delete(id);
  }

  @Operation(summary = "Get the article's author")
  @GetMapping("/{id}/author")
  public JsonApiNullableResponse<PersonResource> author(@PathVariable("id") UUID id) {
    return JsonApiNullableResponse.of(articleReader.author(id));
  }

  @Operation(summary = "List the article's reviewers")
  @GetMapping("/{id}/reviewers")
  public List<PersonResource> reviewers(@PathVariable("id") UUID id) {
    return articleReader.reviewers(id);
  }
}
