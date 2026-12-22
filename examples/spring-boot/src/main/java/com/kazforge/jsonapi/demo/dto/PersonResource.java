package com.kazforge.jsonapi.demo.dto;

import com.kazforge.jsonapi.annotation.JsonApiAttribute;
import com.kazforge.jsonapi.annotation.JsonApiId;
import com.kazforge.jsonapi.annotation.JsonApiResource;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@JsonApiResource(type = PersonResource.TYPE)
public record PersonResource(
    @JsonApiId UUID id,
    @JsonApiAttribute @Schema(description = "Display name", example = "Ada Lovelace") String name) {
  public static final String TYPE = "people";
}
