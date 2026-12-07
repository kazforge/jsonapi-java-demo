package com.kazforge.jsonapi.demo.controller;

import static java.util.stream.Collectors.toSet;

import com.kazforge.jsonapi.core.model.ResourceIdentifier;
import com.kazforge.jsonapi.core.validation.PrimaryDataContext;
import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.exception.InvalidPersonIdentifierException;
import com.kazforge.jsonapi.demo.service.ArticleService;
import com.kazforge.jsonapi.demo.service.UuidValues;
import com.kazforge.jsonapi.spring.webmvc.JsonApiEndpoint;
import com.kazforge.jsonapi.spring.webmvc.document.JsonApiToOneRelationship;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/articles/{id}/relationships")
@JsonApiEndpoint(primaryDataContext = PrimaryDataContext.RELATIONSHIP)
public class ArticleRelationshipController {
  private final ArticleService articles;

  public ArticleRelationshipController(ArticleService articles) {
    this.articles = articles;
  }

  @GetMapping("/author")
  public JsonApiToOneRelationship author(@PathVariable("id") UUID id) {
    UUID authorId = articles.authorId(id);
    return new JsonApiToOneRelationship(authorId == null ? null : personIdentifier(authorId));
  }

  @PatchMapping("/author")
  public ResponseEntity<Void> replaceAuthor(
      @PathVariable("id") UUID id, @RequestBody JsonApiToOneRelationship author) {
    var identifier = author.identifier();
    articles.replaceAuthor(id, () -> identifier == null ? null : personId(identifier));
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/reviewers")
  public List<ResourceIdentifier> reviewers(@PathVariable("id") UUID id) {
    return articles.reviewerIds(id).stream()
        .map(ArticleRelationshipController::personIdentifier)
        .toList();
  }

  @PatchMapping("/reviewers")
  public ResponseEntity<Void> replaceReviewers(
      @PathVariable("id") UUID id, @RequestBody List<ResourceIdentifier> reviewers) {
    articles.replaceReviewers(id, () -> personIds(reviewers));
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/reviewers")
  public ResponseEntity<Void> addReviewers(
      @PathVariable("id") UUID id, @RequestBody List<ResourceIdentifier> reviewers) {
    articles.addReviewers(id, () -> personIds(reviewers));
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/reviewers")
  public ResponseEntity<Void> removeReviewers(
      @PathVariable("id") UUID id, @RequestBody List<ResourceIdentifier> reviewers) {
    articles.removeReviewers(id, personIds(reviewers));
    return ResponseEntity.noContent().build();
  }

  private static Set<UUID> personIds(List<ResourceIdentifier> identifiers) {
    return identifiers.stream().map(ArticleRelationshipController::personId).collect(toSet());
  }

  private static UUID personId(ResourceIdentifier identifier) {
    if (!PersonResource.TYPE.equals(identifier.type()) || identifier.id() == null) {
      throw new InvalidPersonIdentifierException();
    }
    return UuidValues.parse(identifier.id()).orElseThrow(InvalidPersonIdentifierException::new);
  }

  private static ResourceIdentifier personIdentifier(UUID id) {
    return ResourceIdentifier.of(PersonResource.TYPE, id.toString());
  }
}
