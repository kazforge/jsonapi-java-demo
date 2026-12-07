package com.kazforge.jsonapi.demo.mapper;

import static java.util.stream.Collectors.toSet;

import com.kazforge.jsonapi.core.model.ResourceIdentifier;
import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.exception.InvalidPersonIdentifierException;
import com.kazforge.jsonapi.demo.service.UuidValues;
import com.kazforge.jsonapi.spring.webmvc.document.JsonApiToOneRelationship;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class PersonLinkageMapper {
  public @Nullable UUID authorId(JsonApiToOneRelationship author) {
    var identifier = author.identifier();
    return identifier == null ? null : personId(identifier);
  }

  public Set<UUID> personIds(List<ResourceIdentifier> identifiers) {
    return identifiers.stream().map(PersonLinkageMapper::personId).collect(toSet());
  }

  public JsonApiToOneRelationship toOne(@Nullable UUID id) {
    return new JsonApiToOneRelationship(id == null ? null : personIdentifier(id));
  }

  public List<ResourceIdentifier> toMany(List<UUID> ids) {
    return ids.stream().map(PersonLinkageMapper::personIdentifier).toList();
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
