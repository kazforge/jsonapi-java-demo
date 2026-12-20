package com.kazforge.jsonapi.demo.controller;

import com.kazforge.jsonapi.demo.dto.PersonResource;
import com.kazforge.jsonapi.demo.service.PersonService;
import com.kazforge.jsonapi.spring.webmvc.JsonApiEndpoint;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "People", description = "Find people who can write or review articles.")
@RestController
@RequestMapping("/people")
@JsonApiEndpoint
public class PersonController {
  private final PersonService people;

  public PersonController(PersonService people) {
    this.people = people;
  }

  @Operation(summary = "List people")
  @GetMapping
  public List<PersonResource> list() {
    return people.list();
  }

  @Operation(summary = "Get a person")
  @ApiResponse(responseCode = "200", description = "OK")
  @GetMapping("/{id}")
  public PersonResource get(@PathVariable("id") UUID id) {
    return people.get(id);
  }
}
