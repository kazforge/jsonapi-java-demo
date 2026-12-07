package com.kazforge.jsonapi.demo.service;

import static java.util.stream.Collectors.toSet;

import com.kazforge.jsonapi.demo.dto.ArticleCreateRequest;
import com.kazforge.jsonapi.demo.dto.ArticlePatchRequest;
import com.kazforge.jsonapi.demo.dto.ArticleResource;
import com.kazforge.jsonapi.demo.entity.ArticleEntity;
import com.kazforge.jsonapi.demo.entity.ArticleStatus;
import com.kazforge.jsonapi.demo.entity.PersonEntity;
import com.kazforge.jsonapi.demo.exception.ArticleNotFoundException;
import com.kazforge.jsonapi.demo.exception.PublicationRequiresAuthorException;
import com.kazforge.jsonapi.demo.exception.RelatedPersonNotFoundException;
import com.kazforge.jsonapi.demo.exception.RelatedPersonNotFoundException.Relationship;
import com.kazforge.jsonapi.demo.mapper.ArticleMapper;
import com.kazforge.jsonapi.demo.repository.ArticleRepository;
import com.kazforge.jsonapi.demo.repository.PersonRepository;
import com.kazforge.jsonapi.mapping.ResourceReference.ById;
import com.kazforge.jsonapi.patch.PatchPresence;
import com.kazforge.jsonapi.representation.RepresentationSelection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArticleService {
  private final ArticleRepository articleRepository;
  private final PersonRepository personRepository;
  private final ArticleMapper articleMapper;
  private final ArticleReader reader;

  public ArticleService(
      ArticleRepository articleRepository,
      PersonRepository personRepository,
      ArticleMapper articleMapper,
      ArticleReader reader) {
    this.articleRepository = articleRepository;
    this.personRepository = personRepository;
    this.articleMapper = articleMapper;
    this.reader = reader;
  }

  @Transactional
  public ArticleResource create(ArticleCreateRequest request, RepresentationSelection selection) {
    ArticleStatus status = request.status() == null ? ArticleStatus.DRAFT : request.status();
    var article = new ArticleEntity(UUID.randomUUID(), request.title(), request.body(), status);
    var author = request.author();
    article.assignAuthor(resolveAuthor(author == null ? null : author.id()));
    validatePublication(article);
    if (request.reviewers() != null) {
      var reviewerIds = request.reviewers().stream().map(ById::id).collect(toSet());
      article.replaceReviewers(resolveReviewers(reviewerIds));
    }
    return reader.render(articleRepository.save(article), selection);
  }

  @Transactional
  public ArticleResource update(
      UUID id, ArticlePatchRequest request, RepresentationSelection selection) {
    ArticleEntity article = lock(id);
    articleMapper.applyPatchAttributes(request, article);
    if (request.author() instanceof PatchPresence.Present(var author)) {
      article.assignAuthor(resolveAuthor(author == null ? null : author.id()));
    }
    validatePublication(article);
    if (request.reviewers() instanceof PatchPresence.Present(var reviewers)) {
      var reviewerIds = reviewers.stream().map(ById::id).collect(toSet());
      article.replaceReviewers(resolveReviewers(reviewerIds));
    }
    return reader.render(article, selection);
  }

  @Transactional
  public void delete(UUID id) {
    articleRepository.delete(lock(id));
  }

  // Read IDs after locking for replacements and additions so a missing article still wins.
  @Transactional
  public void replaceAuthor(UUID id, Supplier<@Nullable UUID> readAuthorId) {
    ArticleEntity article = lock(id);
    article.assignAuthor(resolveAuthor(readAuthorId.get()));
    validatePublication(article);
  }

  @Transactional
  public void replaceReviewers(UUID id, Supplier<Set<UUID>> readReviewerIds) {
    lock(id).replaceReviewers(resolveReviewers(readReviewerIds.get()));
  }

  @Transactional
  public void addReviewers(UUID id, Supplier<Set<UUID>> readReviewerIds) {
    lock(id).addReviewers(resolveReviewers(readReviewerIds.get()));
  }

  @Transactional
  public void removeReviewers(UUID id, Set<UUID> reviewerIds) {
    lock(id).removeReviewers(reviewerIds);
  }

  private static void validatePublication(ArticleEntity article) {
    if (article.getStatus() == ArticleStatus.PUBLISHED && article.getAuthor() == null) {
      throw new PublicationRequiresAuthorException();
    }
  }

  private ArticleEntity lock(UUID id) {
    return articleRepository.findForUpdate(id).orElseThrow(ArticleNotFoundException::new);
  }

  private @Nullable PersonEntity resolveAuthor(@Nullable UUID personId) {
    if (personId == null) {
      return null;
    }
    return personRepository
        .findById(personId)
        .orElseThrow(() -> new RelatedPersonNotFoundException(Relationship.AUTHOR));
  }

  private List<PersonEntity> resolveReviewers(Set<UUID> personIds) {
    List<PersonEntity> people = personRepository.findAllById(personIds);
    if (people.size() != personIds.size()) {
      throw new RelatedPersonNotFoundException(Relationship.REVIEWERS);
    }
    return people;
  }
}
