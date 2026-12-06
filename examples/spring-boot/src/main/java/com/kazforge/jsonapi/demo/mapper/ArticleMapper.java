package com.kazforge.jsonapi.demo.mapper;

import com.kazforge.jsonapi.demo.dto.ArticlePatchRequest;
import com.kazforge.jsonapi.demo.dto.ArticleResource;
import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.entity.ArticleEntity;
import com.kazforge.jsonapi.demo.entity.ArticleStatus;
import com.kazforge.jsonapi.mapping.ResourceReference;
import com.kazforge.jsonapi.patch.PatchPresence;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class ArticleMapper {
  public void applyPatchAttributes(ArticlePatchRequest request, ArticleEntity article) {
    if (request.title() instanceof PatchPresence.Present<String>(var title)) {
      article.setTitle(title);
    }
    if (request.body() instanceof PatchPresence.Present<String>(var body)) {
      article.setBody(body);
    }
    if (request.status() instanceof PatchPresence.Present<ArticleStatus>(var status)) {
      article.setStatus(status);
    }
  }

  public ArticleResource toResource(
      ArticleEntity article,
      @Nullable UUID authorId,
      List<UUID> reviewerIds,
      Map<UUID, PersonResource> includedPeople) {
    ResourceReference<PersonResource, UUID> author =
        authorId == null ? null : person(authorId, includedPeople);
    List<ResourceReference<PersonResource, UUID>> reviewers =
        reviewerIds.stream().map(reviewerId -> person(reviewerId, includedPeople)).toList();
    return new ArticleResource(
        article.getId(),
        article.getTitle(),
        article.getBody(),
        article.getStatus(),
        author,
        reviewers);
  }

  private ResourceReference<PersonResource, UUID> person(
      UUID id, Map<UUID, PersonResource> includedPeople) {
    var person = includedPeople.get(id);
    return person == null ? ResourceReference.ofId(id) : ResourceReference.ofResource(person);
  }
}
