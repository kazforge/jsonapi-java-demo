package com.kazforge.jsonapi.demo.controller;

import static com.kazforge.jsonapi.demo.controller.ApiExceptionHandler.error;

import com.kazforge.jsonapi.core.model.ErrorSource;
import com.kazforge.jsonapi.demo.exception.RelatedPersonNotFoundException;
import com.kazforge.jsonapi.demo.exception.RelatedPersonNotFoundException.Relationship;
import com.kazforge.jsonapi.spring.webmvc.error.JsonApiErrorResponse;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ArticleController.class)
class ArticleWriteExceptionHandler {
  private static final Map<Relationship, String> POINTERS =
      Map.of(
          Relationship.AUTHOR, "/data/relationships/author/data",
          Relationship.REVIEWERS, "/data/relationships/reviewers/data");

  @ExceptionHandler(RelatedPersonNotFoundException.class)
  ResponseEntity<JsonApiErrorResponse> relatedPersonNotFound(RelatedPersonNotFoundException e) {
    return error(
        HttpStatus.NOT_FOUND,
        "PERSON_NOT_FOUND",
        e.getMessage(),
        ErrorSource.builder().pointer(POINTERS.get(e.relationship())).build());
  }
}
