package com.kazforge.jsonapi.demo.exception;

public class RelatedPersonNotFoundException extends RuntimeException {
  public enum Relationship {
    AUTHOR,
    REVIEWERS
  }

  private final Relationship relationship;

  public RelatedPersonNotFoundException(Relationship relationship) {
    super("Related person not found");
    this.relationship = relationship;
  }

  public Relationship relationship() {
    return relationship;
  }
}
