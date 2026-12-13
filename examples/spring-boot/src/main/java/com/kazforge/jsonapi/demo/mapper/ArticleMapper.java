package com.kazforge.jsonapi.demo.mapper;

import com.kazforge.jsonapi.demo.dto.ArticlePatchRequest;
import com.kazforge.jsonapi.demo.dto.ArticleResource;
import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.entity.ArticleEntity;
import com.kazforge.jsonapi.mapping.ResourceReference;
import com.kazforge.jsonapi.patch.PatchPresence;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class ArticleMapper {
  public void applyPatchAttributes(ArticlePatchRequest request, ArticleEntity article) {
    if (request.title() != null) {
      article.setTitle(request.title());
    }
    if (request.body() instanceof PatchPresence.Present(var body)) {
      article.setBody(body);
    }
    if (request.status() != null) {
      article.setStatus(request.status());
    }
  }

  public ArticleResource toResource(ArticleEntity article, ArticleLinks links) {
    return new ArticleResource(
        article.getId(),
        article.getTitle(),
        article.getBody(),
        article.getStatus(),
        links.author(),
        links.reviewers());
  }

  public record ArticleLinks(
      @Nullable ResourceReference<PersonResource, UUID> author,
      List<ResourceReference<PersonResource, UUID>> reviewers) {}
}
