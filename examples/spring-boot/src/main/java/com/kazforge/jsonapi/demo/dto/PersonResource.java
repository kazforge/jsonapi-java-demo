package com.kazforge.jsonapi.demo.dto;

import com.kazforge.jsonapi.annotation.JsonApiAttribute;
import com.kazforge.jsonapi.annotation.JsonApiId;
import com.kazforge.jsonapi.annotation.JsonApiResource;
import java.util.UUID;

@JsonApiResource(type = PersonResource.TYPE)
public record PersonResource(@JsonApiId UUID id, @JsonApiAttribute String name) {
  public static final String TYPE = "people";
}
