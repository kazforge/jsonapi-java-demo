package com.kazforge.jsonapi.demo.controller;

import static com.kazforge.jsonapi.demo.controller.ApiExceptionHandler.error;

import com.kazforge.jsonapi.core.model.ErrorSource;
import com.kazforge.jsonapi.demo.exception.InvalidPersonIdentifierException;
import com.kazforge.jsonapi.demo.exception.RelatedPersonNotFoundException;
import com.kazforge.jsonapi.spring.webmvc.error.JsonApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ArticleRelationshipController.class)
class ArticleLinkageExceptionHandler {
  private static final ErrorSource LINKAGE_SOURCE = ErrorSource.builder().pointer("/data").build();

  @ExceptionHandler(RelatedPersonNotFoundException.class)
  ResponseEntity<JsonApiErrorResponse> relatedPersonNotFound(RelatedPersonNotFoundException e) {
    return error(HttpStatus.NOT_FOUND, "PERSON_NOT_FOUND", e.getMessage(), LINKAGE_SOURCE);
  }

  @ExceptionHandler(InvalidPersonIdentifierException.class)
  ResponseEntity<JsonApiErrorResponse> invalidPersonIdentifier(InvalidPersonIdentifierException e) {
    return error(
        HttpStatus.BAD_REQUEST, "INVALID_PERSON_IDENTIFIER", e.getMessage(), LINKAGE_SOURCE);
  }
}
