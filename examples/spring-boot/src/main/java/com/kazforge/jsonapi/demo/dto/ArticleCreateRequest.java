package com.kazforge.jsonapi.demo.dto;

import com.kazforge.jsonapi.annotation.JsonApiAttribute;
import com.kazforge.jsonapi.annotation.JsonApiRelationship;
import com.kazforge.jsonapi.annotation.JsonApiResource;
import com.kazforge.jsonapi.demo.config.PublishingLimits;
import com.kazforge.jsonapi.demo.entity.ArticleEntity;
import com.kazforge.jsonapi.demo.entity.ArticleStatus;
import com.kazforge.jsonapi.mapping.ResourceReference.ById;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@JsonApiResource(type = ArticleResource.TYPE)
public record ArticleCreateRequest(
    @JsonApiAttribute
        @Schema(description = "Article headline", example = "Birds of the city")
        @NotBlank
        @Size(max = ArticleEntity.MAX_TITLE_LENGTH)
        @Pattern(regexp = PublishingLimits.VALID_TEXT)
        String title,
    @JsonApiAttribute
        @Schema(
            description = "Full article text",
            example = "Swifts nest under the eaves of older buildings.")
        @Pattern(regexp = PublishingLimits.VALID_TEXT)
        @Nullable String body,
    @JsonApiAttribute
        @Schema(
            description = "Defaults to DRAFT. Publishing requires an author.",
            example = "DRAFT")
        @Nullable ArticleStatus status,
    @JsonApiRelationship @Nullable ById<PersonResource, UUID> author,
    @JsonApiRelationship @Nullable List<ById<PersonResource, UUID>> reviewers) {}
