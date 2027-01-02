package com.kazforge.jsonapi.demo.controller;

import com.kazforge.jsonapi.api.JsonApi;
import com.kazforge.jsonapi.core.model.ResourceIdentifier;
import com.kazforge.jsonapi.core.validation.PrimaryDataContext;
import com.kazforge.jsonapi.demo.mapper.PersonLinkageMapper;
import com.kazforge.jsonapi.demo.service.ArticleReader;
import com.kazforge.jsonapi.demo.service.ArticleService;
import com.kazforge.jsonapi.spring.webmvc.JsonApiEndpoint;
import com.kazforge.jsonapi.spring.webmvc.document.JsonApiToOneRelationship;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Articles")
@RestController
@RequestMapping("/articles/{id}/relationships")
@JsonApiEndpoint(primaryDataContext = PrimaryDataContext.RELATIONSHIP)
public class ArticleRelationshipController {
  private final ArticleService articleService;
  private final ArticleReader articleReader;
  private final PersonLinkageMapper linkage;

  public ArticleRelationshipController(
      ArticleService articleService, ArticleReader articleReader, PersonLinkageMapper linkage) {
    this.articleService = articleService;
    this.articleReader = articleReader;
    this.linkage = linkage;
  }

  @Operation(summary = "Get the author's identifier")
  @GetMapping("/author")
  public JsonApiToOneRelationship author(@PathVariable("id") UUID id) {
    return linkage.toOne(articleReader.authorId(id));
  }

  @Operation(summary = "Set or clear the author")
  @ApiResponse(
      responseCode = "409",
      description = "Conflict",
      content =
          @Content(
              mediaType = JsonApi.MEDIA_TYPE,
              examples = @ExampleObject(value = ArticleController.PUBLICATION_CONFLICT_EXAMPLE)))
  @PatchMapping("/author")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void replaceAuthor(
      @PathVariable("id") UUID id, @RequestBody JsonApiToOneRelationship author) {
    articleService.replaceAuthor(id, () -> linkage.authorId(author));
  }

  @Operation(summary = "List reviewer identifiers")
  @GetMapping("/reviewers")
  public List<ResourceIdentifier> reviewers(@PathVariable("id") UUID id) {
    return linkage.toMany(articleReader.reviewerIds(id));
  }

  @Operation(summary = "Replace all reviewers")
  @PatchMapping("/reviewers")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void replaceReviewers(
      @PathVariable("id") UUID id, @RequestBody List<ResourceIdentifier> reviewers) {
    articleService.replaceReviewers(id, () -> linkage.personIds(reviewers));
  }

  @Operation(summary = "Add reviewers")
  @PostMapping("/reviewers")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void addReviewers(
      @PathVariable("id") UUID id, @RequestBody List<ResourceIdentifier> reviewers) {
    articleService.addReviewers(id, () -> linkage.personIds(reviewers));
  }

  @Operation(summary = "Remove selected reviewers")
  @DeleteMapping("/reviewers")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void removeReviewers(
      @PathVariable("id") UUID id, @RequestBody List<ResourceIdentifier> reviewers) {
    articleService.removeReviewers(id, linkage.personIds(reviewers));
  }
}
