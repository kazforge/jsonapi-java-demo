package com.kazforge.jsonapi.demo.mapper;

import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.entity.PersonEntity;
import org.springframework.stereotype.Component;

@Component
public class PersonMapper {
  public PersonResource toResource(PersonEntity person) {
    return new PersonResource(person.getId(), person.getName());
  }
}
