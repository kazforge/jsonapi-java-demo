package com.kazforge.jsonapi.demo.service;

import com.kazforge.jsonapi.demo.config.ArticleIncludes;
import com.kazforge.jsonapi.demo.dto.ArticleQuery;
import com.kazforge.jsonapi.demo.dto.ArticleResource;
import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.entity.ArticleEntity;
import com.kazforge.jsonapi.demo.entity.PersonEntity;
import com.kazforge.jsonapi.demo.exception.ArticleNotFoundException;
import com.kazforge.jsonapi.demo.mapper.ArticleMapper;
import com.kazforge.jsonapi.demo.mapper.ArticleMapper.ArticleLinks;
import com.kazforge.jsonapi.demo.mapper.PersonMapper;
import com.kazforge.jsonapi.demo.repository.ArticleRepository;
import com.kazforge.jsonapi.demo.repository.PersonRepository;
import com.kazforge.jsonapi.mapping.ResourceReference;
import com.kazforge.jsonapi.representation.RepresentationSelection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArticleReader {
  private final ArticleRepository articleRepository;
  private final PersonRepository personRepository;
  private final ArticleMapper articleMapper;
  private final PersonMapper personMapper;
  private final ArticleIncludeGuard includes;

  public ArticleReader(
      ArticleRepository articleRepository,
      PersonRepository personRepository,
      ArticleMapper articleMapper,
      PersonMapper personMapper,
      ArticleIncludeGuard includes) {
    this.articleRepository = articleRepository;
    this.personRepository = personRepository;
    this.articleMapper = articleMapper;
    this.personMapper = personMapper;
    this.includes = includes;
  }

  @Transactional(readOnly = true)
  public Page<ArticleResource> search(ArticleQuery query) {
    RepresentationSelection selection = query.requested().selection();
    includes.requireSupported(selection);
    Pageable pageable = ArticlePageRequest.of(query);
    Page<ArticleEntity> page =
        query.status() == null
            ? articleRepository.findAll(pageable)
            : articleRepository.findByStatus(query.status(), pageable);
    List<ArticleResource> resources = toResources(page.getContent(), selection);
    return new PageImpl<>(resources, pageable, page.getTotalElements());
  }

  @Transactional(readOnly = true)
  public ArticleResource get(UUID id, RepresentationSelection selection) {
    includes.requireSupported(selection);
    return render(find(id), selection);
  }

  @Transactional(readOnly = true)
  public @Nullable PersonResource author(UUID id) {
    PersonEntity author = find(id).getAuthor();
    return author == null ? null : personMapper.toResource(author);
  }

  @Transactional(readOnly = true)
  public List<PersonResource> reviewers(UUID id) {
    find(id);
    List<UUID> reviewerIds = reviewerIds(List.of(id)).getOrDefault(id, List.of());
    Map<UUID, PersonEntity> people = peopleById(Set.copyOf(reviewerIds));
    return reviewerIds.stream().map(people::get).map(personMapper::toResource).toList();
  }

  @Transactional(readOnly = true)
  public @Nullable UUID authorId(UUID id) {
    find(id);
    return authorIds(List.of(id)).get(id);
  }

  @Transactional(readOnly = true)
  public List<UUID> reviewerIds(UUID id) {
    find(id);
    return reviewerIds(List.of(id)).getOrDefault(id, List.of());
  }

  ArticleResource render(ArticleEntity article, RepresentationSelection selection) {
    return toResources(List.of(article), selection).getFirst();
  }

  private ArticleEntity find(UUID id) {
    return articleRepository.findById(id).orElseThrow(ArticleNotFoundException::new);
  }

  private List<ArticleResource> toResources(
      List<ArticleEntity> articles, RepresentationSelection selection) {
    if (articles.isEmpty()) {
      return List.of();
    }
    List<UUID> articleIds = articles.stream().map(ArticleEntity::getId).toList();
    Map<UUID, UUID> authorIds = authorIds(articleIds);
    Map<UUID, List<UUID>> reviewerIds = reviewerIds(articleIds);
    Map<UUID, PersonResource> includedPeople = includedPeople(authorIds, reviewerIds, selection);
    return articles.stream()
        .map(
            article -> {
              var id = article.getId();
              var links =
                  articleLinks(
                      authorIds.get(id), reviewerIds.getOrDefault(id, List.of()), includedPeople);
              return articleMapper.toResource(article, links);
            })
        .toList();
  }

  private static ArticleLinks articleLinks(
      @Nullable UUID authorId, List<UUID> reviewerIds, Map<UUID, PersonResource> includedPeople) {
    var author = authorId == null ? null : personReference(authorId, includedPeople);
    var reviewers = reviewerIds.stream().map(id -> personReference(id, includedPeople)).toList();
    return new ArticleLinks(author, reviewers);
  }

  private static ResourceReference<PersonResource, UUID> personReference(
      UUID id, Map<UUID, PersonResource> includedPeople) {
    var person = includedPeople.get(id);
    return person == null ? ResourceReference.ofId(id) : ResourceReference.ofResource(person);
  }

  private Map<UUID, UUID> authorIds(List<UUID> articleIds) {
    Map<UUID, UUID> result = new HashMap<>();
    articleRepository
        .findAuthorLinks(articleIds)
        .forEach(link -> result.put(link.getArticleId(), link.getPersonId()));
    return result;
  }

  private Map<UUID, List<UUID>> reviewerIds(List<UUID> articleIds) {
    Map<UUID, List<UUID>> result = new HashMap<>();
    articleRepository
        .findReviewerLinks(articleIds)
        .forEach(
            link ->
                result
                    .computeIfAbsent(link.getArticleId(), ignored -> new ArrayList<>())
                    .add(link.getPersonId()));
    return result;
  }

  private Map<UUID, PersonResource> includedPeople(
      Map<UUID, UUID> authorIds,
      Map<UUID, List<UUID>> reviewerIds,
      RepresentationSelection selection) {
    Set<UUID> ids = new LinkedHashSet<>();
    if (selection.includePaths().contains(ArticleIncludes.AUTHOR)) {
      ids.addAll(authorIds.values());
    }
    if (selection.includePaths().contains(ArticleIncludes.REVIEWERS)) {
      reviewerIds.values().forEach(ids::addAll);
    }
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<UUID, PersonResource> people = new HashMap<>();
    personRepository
        .findAllById(ids)
        .forEach(person -> people.put(person.getId(), personMapper.toResource(person)));
    return people;
  }

  private Map<UUID, PersonEntity> peopleById(Set<UUID> ids) {
    Map<UUID, PersonEntity> people = new HashMap<>();
    personRepository.findAllById(ids).forEach(person -> people.put(person.getId(), person));
    return people;
  }
}
