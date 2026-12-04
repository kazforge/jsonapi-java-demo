package com.kazforge.jsonapi.demo.dto;

import com.kazforge.jsonapi.annotation.JsonApiAttribute;
import com.kazforge.jsonapi.annotation.JsonApiId;
import com.kazforge.jsonapi.annotation.JsonApiRelationship;
import com.kazforge.jsonapi.annotation.JsonApiResource;
import com.kazforge.jsonapi.demo.entity.ArticleStatus;
import com.kazforge.jsonapi.mapping.ResourceReference;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@JsonApiResource(type = ArticleResource.TYPE)
public record ArticleResource(
    @JsonApiId UUID id,
    @JsonApiAttribute String title,
    @JsonApiAttribute @Nullable String body,
    @JsonApiAttribute ArticleStatus status,
    @JsonApiRelationship @Nullable ResourceReference<PersonResource, UUID> author,
    @JsonApiRelationship List<ResourceReference<PersonResource, UUID>> reviewers) {
  public static final String TYPE = "articles";
}
