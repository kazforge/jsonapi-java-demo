package com.kazforge.jsonapi.demo.dto;

import com.kazforge.jsonapi.annotation.JsonApiAttribute;
import com.kazforge.jsonapi.annotation.JsonApiId;
import com.kazforge.jsonapi.annotation.JsonApiRelationship;
import com.kazforge.jsonapi.annotation.JsonApiResource;
import com.kazforge.jsonapi.demo.config.PublishingLimits;
import com.kazforge.jsonapi.demo.entity.ArticleEntity;
import com.kazforge.jsonapi.demo.entity.ArticleStatus;
import com.kazforge.jsonapi.mapping.ResourceReference.ById;
import com.kazforge.jsonapi.patch.PatchPresence;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@JsonApiResource(type = ArticleResource.TYPE)
public record ArticlePatchRequest(
    @JsonApiId UUID id,
    // @NotBlank would also reject an omitted title, which binds as Java null.
    @JsonApiAttribute
        @Schema(description = "Replacement headline", example = "Birds of the city in spring")
        @Size(max = ArticleEntity.MAX_TITLE_LENGTH)
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*")
        @Pattern(regexp = PublishingLimits.VALID_TEXT)
        @Nullable String title,
    @JsonApiAttribute
        @Schema(
            description = "Send null to clear the text or omit it to keep the current text.",
            example = "Swifts return to the city in April.")
        PatchPresence<@Pattern(regexp = PublishingLimits.VALID_TEXT) @Nullable String> body,
    @JsonApiAttribute @Schema(description = "Publishing requires an author.", example = "DRAFT")
        @Nullable ArticleStatus status,
    @JsonApiRelationship PatchPresence<@Nullable ById<PersonResource, UUID>> author,
    @JsonApiRelationship PatchPresence<@NotNull List<ById<PersonResource, UUID>>> reviewers) {}
